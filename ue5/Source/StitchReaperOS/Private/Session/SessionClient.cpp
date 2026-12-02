#include "Session/SessionClient.h"

#include "Containers/StringConv.h"
#include "Dom/JsonObject.h"
#include "Dom/JsonValue.h"
#include "HAL/PlatformMisc.h"
#include "HAL/PlatformProcess.h"
#include "IPAddress.h"
#include "Misc/Base64.h"
#include "Misc/FileHelper.h"
#include "Misc/Paths.h"
#include "Serialization/JsonReader.h"
#include "Serialization/JsonSerializer.h"
#include "Serialization/JsonWriter.h"
#include "SocketSubsystem.h"
#include "Sockets.h"
#include "Templates/NumericLimits.h"
#include "Terminal/TerminalScreen.h"

DEFINE_LOG_CATEGORY_STATIC(LogVeraSession, Log, All);

namespace
{
constexpr int32 ProtocolVersion = 1;
constexpr int32 MaxLineBytes = 256 * 1024;
constexpr int32 ReadBufferBytes = 16 * 1024;
constexpr int32 MaxReadsPerTick = 8;

bool Reject(FString& OutError, const FString& Message)
{
	OutError = Message;
	return false;
}

bool ReadString(const FJsonObject& Object, const FString& Field, FString& OutValue,
	bool bRequired, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Object.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		if (!bRequired)
		{
			return true;
		}
		return Reject(OutError, FString::Printf(TEXT("%s: missing string"), *Field));
	}
	if (Value->Type != EJson::String)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected a string"), *Field));
	}
	OutValue = Value->AsString();
	return true;
}

bool ReadInt(const FJsonObject& Object, const FString& Field, int32& OutValue,
	bool bRequired, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Object.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		if (!bRequired)
		{
			return true;
		}
		return Reject(OutError, FString::Printf(TEXT("%s: missing integer"), *Field));
	}
	if (Value->Type != EJson::Number)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected an integer"), *Field));
	}
	const double Number = Value->AsNumber();
	if (!FMath::IsFinite(Number)
		|| Number < TNumericLimits<int32>::Min()
		|| Number > TNumericLimits<int32>::Max()
		|| FMath::FloorToDouble(Number) != Number)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected an integer"), *Field));
	}
	OutValue = static_cast<int32>(Number);
	return true;
}

bool ReadBool(const FJsonObject& Object, const FString& Field, bool& bOutValue,
	bool bRequired, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Object.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		if (!bRequired)
		{
			return true;
		}
		return Reject(OutError, FString::Printf(TEXT("%s: missing boolean"), *Field));
	}
	if (Value->Type != EJson::Boolean)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected a boolean"), *Field));
	}
	bOutValue = Value->AsBool();
	return true;
}

bool ParsePhase(const FString& Text, ESessionPhase& OutPhase)
{
	if (Text == TEXT("booting")) { OutPhase = ESessionPhase::Booting; return true; }
	if (Text == TEXT("login")) { OutPhase = ESessionPhase::Login; return true; }
	if (Text == TEXT("desktop")) { OutPhase = ESessionPhase::Desktop; return true; }
	if (Text == TEXT("exiting")) { OutPhase = ESessionPhase::Exiting; return true; }
	return false;
}

bool ParseState(const FJsonObject& Object, FSessionState& OutState, FString& OutError)
{
	FString PhaseText;
	if (!ReadString(Object, TEXT("phase"), PhaseText, true, OutError))
	{
		return false;
	}
	if (!ParsePhase(PhaseText, OutState.Phase))
	{
		return Reject(OutError, FString::Printf(TEXT("state: unknown phase %s"), *PhaseText));
	}
	if (!ReadString(Object, TEXT("profile"), OutState.Profile, false, OutError)) { return false; }
	if (!ReadString(Object, TEXT("last_app"), OutState.LastApp, false, OutError)) { return false; }

	OutState.Windows.Reset();
	const FString WindowsField(TEXT("windows"));
	const TSharedPtr<FJsonValue> WindowsValue = Object.TryGetField(WindowsField);
	if (WindowsValue.IsValid() && WindowsValue->Type != EJson::Null)
	{
		if (WindowsValue->Type != EJson::Array)
		{
			return Reject(OutError, TEXT("state.windows: expected a list"));
		}
		const TArray<TSharedPtr<FJsonValue>>& Windows = WindowsValue->AsArray();
		for (int32 Index = 0; Index < Windows.Num(); ++Index)
		{
			const FString Where = FString::Printf(TEXT("state.windows[%d]"), Index);
			if (!Windows[Index].IsValid() || Windows[Index]->Type != EJson::Object)
			{
				return Reject(OutError, FString::Printf(TEXT("%s: expected an object"), *Where));
			}
			const TSharedPtr<FJsonObject> Window = Windows[Index]->AsObject();
			FSessionWindow Parsed;
			if (!ReadString(*Window, TEXT("id"), Parsed.Id, true, OutError)) { return false; }
			if (Parsed.Id.IsEmpty())
			{
				return Reject(OutError, FString::Printf(TEXT("%s: empty window id"), *Where));
			}
			if (!ReadString(*Window, TEXT("app"), Parsed.App, true, OutError)) { return false; }
			if (!ReadInt(*Window, TEXT("x"), Parsed.X, false, OutError)) { return false; }
			if (!ReadInt(*Window, TEXT("y"), Parsed.Y, false, OutError)) { return false; }
			if (!ReadInt(*Window, TEXT("w"), Parsed.W, false, OutError)) { return false; }
			if (!ReadInt(*Window, TEXT("h"), Parsed.H, false, OutError)) { return false; }
			if (!ReadInt(*Window, TEXT("z"), Parsed.Z, false, OutError)) { return false; }
			OutState.Windows.Add(MoveTemp(Parsed));
		}
	}

	OutState.Dock.Reset();
	const FString DockField(TEXT("dock"));
	const TSharedPtr<FJsonValue> DockValue = Object.TryGetField(DockField);
	if (DockValue.IsValid() && DockValue->Type == EJson::Array)
	{
		for (const TSharedPtr<FJsonValue>& Entry : DockValue->AsArray())
		{
			if (!Entry.IsValid() || Entry->Type != EJson::String)
			{
				return Reject(OutError, TEXT("state.dock: expected a list of strings"));
			}
			OutState.Dock.Add(Entry->AsString());
		}
	}
	return true;
}

bool ParseColor(const TSharedPtr<FJsonValue>& Value, const FString& Where,
	FTerminalColor& OutColour, FString& OutError)
{
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		return true;
	}
	if (Value->Type == EJson::Number)
	{
		const double Number = Value->AsNumber();
		if (!FMath::IsFinite(Number) || Number < 0 || Number > 255
			|| FMath::FloorToDouble(Number) != Number)
		{
			return Reject(OutError, FString::Printf(
				TEXT("%s: palette index must be 0..255"), *Where));
		}
		OutColour = FTerminalColor::FromIndex(static_cast<uint8>(Number));
		return true;
	}
	if (Value->Type == EJson::Array)
	{
		const TArray<TSharedPtr<FJsonValue>>& Items = Value->AsArray();
		if (Items.Num() != 3)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: expected [r, g, b]"), *Where));
		}
		uint8 Components[3] = {0, 0, 0};
		for (int32 Index = 0; Index < 3; ++Index)
		{
			if (!Items[Index].IsValid() || Items[Index]->Type != EJson::Number)
			{
				return Reject(OutError, FString::Printf(
					TEXT("%s: component %d is not a number"), *Where, Index));
			}
			const double Number = Items[Index]->AsNumber();
			if (!FMath::IsFinite(Number) || Number < 0 || Number > 255
				|| FMath::FloorToDouble(Number) != Number)
			{
				return Reject(OutError, FString::Printf(
					TEXT("%s: component %d must be 0..255"), *Where, Index));
			}
			Components[Index] = static_cast<uint8>(Number);
		}
		OutColour = FTerminalColor::FromRgb(Components[0], Components[1], Components[2]);
		return true;
	}
	return Reject(OutError, FString::Printf(
		TEXT("%s: expected null, an index or [r, g, b]"), *Where));
}

bool ParseStyle(const TArray<TSharedPtr<FJsonValue>>& Items, const FString& Where,
	FTerminalStyle& OutStyle, FString& OutError)
{
	if (Items.Num() != 3)
	{
		return Reject(OutError, FString::Printf(
			TEXT("%s: expected [fg, bg, flags]"), *Where));
	}
	if (!ParseColor(Items[0], Where + TEXT(".fg"), OutStyle.Foreground, OutError)) { return false; }
	if (!ParseColor(Items[1], Where + TEXT(".bg"), OutStyle.Background, OutError)) { return false; }

	if (!Items[2].IsValid() || Items[2]->Type != EJson::Number)
	{
		return Reject(OutError, FString::Printf(TEXT("%s.flags: expected an integer"), *Where));
	}
	const double Flags = Items[2]->AsNumber();
	if (!FMath::IsFinite(Flags) || Flags < 0 || Flags > 255
		|| FMath::FloorToDouble(Flags) != Flags)
	{
		return Reject(OutError, FString::Printf(TEXT("%s.flags: expected 0..255"), *Where));
	}
	// Mask unknown high bits: a newer producer may add attributes this reader
	// does not know, but they must not make an otherwise valid frame fail.
	OutStyle.Flags = static_cast<ETerminalFlags>(static_cast<uint8>(Flags) & 0x7F);
	return true;
}

bool ParseRun(const TSharedPtr<FJsonValue>& Value, const FString& Where,
	FTerminalRun& OutRun, FString& OutError)
{
	if (!Value.IsValid() || Value->Type != EJson::Array)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected [text, style]"), *Where));
	}
	const TArray<TSharedPtr<FJsonValue>>& Items = Value->AsArray();
	if (Items.Num() != 2)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected [text, style]"), *Where));
	}
	if (!Items[0].IsValid() || Items[0]->Type != EJson::String)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: text must be a string"), *Where));
	}
	OutRun.Text = Items[0]->AsString();
	if (!Items[1].IsValid() || Items[1]->Type != EJson::Array)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: style must be [fg, bg, flags]"), *Where));
	}
	return ParseStyle(Items[1]->AsArray(), Where + TEXT(".style"), OutRun.Style, OutError);
}

bool ParseTerminalFrame(const FJsonObject& Object, FTerminalFrame& OutFrame, FString& OutError)
{
	if (!ReadString(Object, TEXT("window"), OutFrame.Window, true, OutError)) { return false; }
	if (OutFrame.Window.IsEmpty())
	{
		return Reject(OutError, TEXT("terminal.frame: empty window id"));
	}
	if (!ReadInt(Object, TEXT("rows"), OutFrame.Rows, true, OutError)) { return false; }
	if (!ReadInt(Object, TEXT("cols"), OutFrame.Cols, true, OutError)) { return false; }
	if (OutFrame.Rows < 1 || OutFrame.Rows > FTerminalScreen::MaxRows)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: rows=%d outside 1..%d"), OutFrame.Rows, FTerminalScreen::MaxRows));
	}
	if (OutFrame.Cols < 1 || OutFrame.Cols > FTerminalScreen::MaxCols)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: cols=%d outside 1..%d"), OutFrame.Cols, FTerminalScreen::MaxCols));
	}

	const FString CursorField(TEXT("cursor"));
	const TSharedPtr<FJsonValue> CursorValue = Object.TryGetField(CursorField);
	if (CursorValue.IsValid() && CursorValue->Type == EJson::Object)
	{
		const TSharedPtr<FJsonObject> Cursor = CursorValue->AsObject();
		if (!ReadInt(*Cursor, TEXT("row"), OutFrame.Cursor.Row, false, OutError)) { return false; }
		if (!ReadInt(*Cursor, TEXT("col"), OutFrame.Cursor.Col, false, OutError)) { return false; }
		if (!ReadBool(*Cursor, TEXT("visible"), OutFrame.Cursor.bVisible, false, OutError)) { return false; }
	}
	if (OutFrame.Cursor.Row < 0 || OutFrame.Cursor.Row >= OutFrame.Rows
		|| OutFrame.Cursor.Col < 0 || OutFrame.Cursor.Col >= OutFrame.Cols)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: cursor (%d,%d) outside %dx%d"),
			OutFrame.Cursor.Row, OutFrame.Cursor.Col, OutFrame.Rows, OutFrame.Cols));
	}

	const FString DirtyField(TEXT("dirty"));
	const TSharedPtr<FJsonValue> DirtyValue = Object.TryGetField(DirtyField);
	if (!DirtyValue.IsValid() || DirtyValue->Type != EJson::Array)
	{
		return Reject(OutError, TEXT("terminal.frame: dirty must be a list"));
	}
	const TArray<TSharedPtr<FJsonValue>>& Dirty = DirtyValue->AsArray();
	if (Dirty.Num() > OutFrame.Rows)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: %d dirty rows for %d rows"), Dirty.Num(), OutFrame.Rows));
	}

	OutFrame.DirtyRows.Reset();
	OutFrame.DirtyRows.Reserve(Dirty.Num());
	for (int32 Index = 0; Index < Dirty.Num(); ++Index)
	{
		const FString Where = FString::Printf(TEXT("terminal.frame.dirty[%d]"), Index);
		if (!Dirty[Index].IsValid() || Dirty[Index]->Type != EJson::Array)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: expected [row, runs]"), *Where));
		}
		const TArray<TSharedPtr<FJsonValue>>& Parts = Dirty[Index]->AsArray();
		if (Parts.Num() != 2)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: expected [row, runs]"), *Where));
		}
		if (!Parts[0].IsValid() || Parts[0]->Type != EJson::Number)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: row must be an integer"), *Where));
		}
		const double RowNumber = Parts[0]->AsNumber();
		if (!FMath::IsFinite(RowNumber) || FMath::FloorToDouble(RowNumber) != RowNumber
			|| RowNumber < 0 || RowNumber >= OutFrame.Rows)
		{
			return Reject(OutError, FString::Printf(
				TEXT("%s: row %s outside 0..%d"), *Where,
				*FString::SanitizeFloat(RowNumber), OutFrame.Rows - 1));
		}
		if (!Parts[1].IsValid() || Parts[1]->Type != EJson::Array)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: runs must be a list"), *Where));
		}
		const TArray<TSharedPtr<FJsonValue>>& Runs = Parts[1]->AsArray();
		if (Runs.Num() > OutFrame.Cols)
		{
			return Reject(OutError, FString::Printf(
				TEXT("%s: %d runs for %d columns"), *Where, Runs.Num(), OutFrame.Cols));
		}

		FTerminalDirtyRow ParsedRow;
		ParsedRow.Row = static_cast<int32>(RowNumber);
		ParsedRow.Runs.Reserve(Runs.Num());
		for (int32 RunIndex = 0; RunIndex < Runs.Num(); ++RunIndex)
		{
			FTerminalRun Run;
			const FString RunWhere = FString::Printf(TEXT("%s.runs[%d]"), *Where, RunIndex);
			if (!ParseRun(Runs[RunIndex], RunWhere, Run, OutError))
			{
				return false;
			}
			ParsedRow.Runs.Add(MoveTemp(Run));
		}
		OutFrame.DirtyRows.Add(MoveTemp(ParsedRow));
	}
	return true;
}

bool ParseCloseResult(const FJsonObject& Object, FSessionCloseResult& OutResult, FString& OutError)
{
	if (!ReadString(Object, TEXT("window"), OutResult.Window, false, OutError)) { return false; }
	if (!ReadString(Object, TEXT("app"), OutResult.App, false, OutError)) { return false; }
	if (!ReadString(Object, TEXT("method"), OutResult.Method, false, OutError)) { return false; }
	if (!ReadInt(Object, TEXT("exit_status"), OutResult.ExitStatus, false, OutError)) { return false; }
	if (!ReadBool(Object, TEXT("clean"), OutResult.bClean, false, OutError)) { return false; }
	return true;
}

TSharedRef<FJsonObject> MakeIntent(const TCHAR* Name)
{
	TSharedRef<FJsonObject> Message = MakeShared<FJsonObject>();
	Message->SetStringField(TEXT("type"), TEXT("intent"));
	Message->SetStringField(TEXT("name"), Name);
	return Message;
}
} // namespace

FSessionClient::~FSessionClient()
{
	Disconnect();
}

bool FSessionClient::Connect()
{
	Disconnect();
	Stats = FSessionStats();
	bHelloSent = false;

	FString Error;
	if (!LoadEndpoint(Error))
	{
		ReportError(TEXT("endpoint_error"), Error);
		return false;
	}

	ISocketSubsystem* SocketSubsystem = ISocketSubsystem::Get(PLATFORM_SOCKETSUBSYSTEM);
	if (SocketSubsystem == nullptr)
	{
		ReportError(TEXT("connection_error"), TEXT("no socket subsystem on this platform"));
		return false;
	}

	TSharedRef<FInternetAddr> Address = SocketSubsystem->CreateInternetAddr();
	bool bValidAddress = false;
	Address->SetIp(*Endpoint.Host, bValidAddress);
	if (!bValidAddress)
	{
		ReportError(TEXT("connection_error"), TEXT("invalid loopback address"));
		return false;
	}
	Address->SetPort(Endpoint.Port);

	FSocket* NewSocket = SocketSubsystem->CreateSocket(NAME_Stream, TEXT("VeraSessionClient"), false);
	if (NewSocket == nullptr)
	{
		ReportError(TEXT("connection_error"), TEXT("could not create a stream socket"));
		return false;
	}
	NewSocket->SetNoDelay(true);
	if (!NewSocket->Connect(*Address))
	{
		SocketSubsystem->DestroySocket(NewSocket);
		ReportError(TEXT("connection_error"), FString::Printf(
			TEXT("could not connect to 127.0.0.1:%d"), Endpoint.Port));
		return false;
	}

	NewSocket->SetNonBlocking(true);
	Socket = NewSocket;
	Pending.Reset();
	bDiscardingOversized = false;

	TSharedRef<FJsonObject> Hello = MakeShared<FJsonObject>();
	Hello->SetStringField(TEXT("type"), TEXT("hello"));
	Hello->SetNumberField(TEXT("protocol"), ProtocolVersion);
	Hello->SetStringField(TEXT("token"), Endpoint.Token);
	Hello->SetStringField(TEXT("client"), ClientName);
	if (!SendObject(Hello))
	{
		ReportError(TEXT("connection_error"), TEXT("could not send hello"));
		return false;
	}

	bHelloSent = true;
	++Stats.Connections;
	UE_LOG(LogVeraSession, Log, TEXT("connected to session %s:%d"), *Endpoint.Host, Endpoint.Port);
	OnConnectionChanged.ExecuteIfBound(true);
	return true;
}

void FSessionClient::Disconnect()
{
	bHelloSent = false;
	Pending.Reset();
	bDiscardingOversized = false;

	if (Socket == nullptr)
	{
		return;
	}
	Socket->Close();
	if (ISocketSubsystem* SocketSubsystem = ISocketSubsystem::Get(PLATFORM_SOCKETSUBSYSTEM))
	{
		SocketSubsystem->DestroySocket(Socket);
	}
	Socket = nullptr;
	OnConnectionChanged.ExecuteIfBound(false);
}

void FSessionClient::Tick()
{
	if (Socket == nullptr)
	{
		return;
	}
	ReadAvailable();
}

bool FSessionClient::LoadEndpoint(FString& OutError)
{
	FString Path = EndpointPath;
	if (Path.IsEmpty())
	{
		const FString Configured = FPlatformMisc::GetEnvironmentVariable(TEXT("STITCHREAPEROS_ENDPOINT"));
		Path = !Configured.IsEmpty()
			? Configured
			: FPaths::Combine(FString(FPlatformProcess::UserHomeDir()),
				TEXT(".stitchreaperos"), TEXT("session.endpoint"));
	}

	FString Text;
	if (!FFileHelper::LoadFileToString(Text, *Path))
	{
		OutError = FString::Printf(TEXT("session endpoint not found: %s"), *Path);
		return false;
	}

	TSharedPtr<FJsonObject> Object;
	const TSharedRef<TJsonReader<>> Reader = TJsonReaderFactory<>::Create(Text);
	if (!FJsonSerializer::Deserialize(Reader, Object) || !Object.IsValid())
	{
		OutError = TEXT("invalid session endpoint");
		return false;
	}

	FString Token;
	int32 Port = 0;
	if (!ReadString(*Object, TEXT("token"), Token, true, OutError)) { return false; }
	if (!ReadInt(*Object, TEXT("port"), Port, true, OutError)) { return false; }
	if (Token.IsEmpty() || Port <= 0 || Port > 65535)
	{
		OutError = TEXT("invalid session endpoint");
		return false;
	}

	Endpoint.Host = TEXT("127.0.0.1");
	Endpoint.Port = Port;
	Endpoint.Token = Token;
	return true;
}

bool FSessionClient::EnsureReady()
{
	if (Socket != nullptr && bHelloSent)
	{
		return true;
	}
	Stats.LastError = TEXT("session is not connected");
	return false;
}

bool FSessionClient::SendObject(const TSharedRef<FJsonObject>& Message)
{
	if (Socket == nullptr)
	{
		Stats.LastError = TEXT("session is not connected");
		return false;
	}

	FString Line;
	const TSharedRef<TJsonWriter<>> Writer = TJsonWriterFactory<>::Create(&Line);
	if (!FJsonSerializer::Serialize(Message, Writer))
	{
		Stats.LastError = TEXT("could not serialize a session message");
		return false;
	}
	Line.AppendChar(static_cast<TCHAR>('\n'));

	const FTCHARToUTF8 Utf8(*Line);
	TArray<uint8> Bytes;
	if (Utf8.Length() > 0)
	{
		Bytes.Append(reinterpret_cast<const uint8*>(Utf8.Get()), Utf8.Length());
	}

	int32 Sent = 0;
	if (Bytes.Num() == 0 || !Socket->Send(Bytes.GetData(), Bytes.Num(), Sent)
		|| Sent != Bytes.Num())
	{
		CloseSocket(TEXT("session send failed"));
		return false;
	}
	return true;
}

void FSessionClient::ReadAvailable()
{
	ISocketSubsystem* SocketSubsystem = ISocketSubsystem::Get(PLATFORM_SOCKETSUBSYSTEM);
	if (SocketSubsystem == nullptr)
	{
		CloseSocket(TEXT("socket subsystem disappeared"));
		return;
	}

	uint8 Buffer[ReadBufferBytes];
	for (int32 Pass = 0; Pass < MaxReadsPerTick && Socket != nullptr; ++Pass)
	{
		int32 BytesRead = 0;
		const bool bRead = Socket->Recv(Buffer, ReadBufferBytes, BytesRead, ESocketReceiveFlags::None);
		if (!bRead)
		{
			const ESocketErrors Error = SocketSubsystem->GetLastErrorCode();
			if (Error == ESocketErrors::SE_EWOULDBLOCK || Error == ESocketErrors::SE_NO_ERROR)
			{
				return;
			}
			const FString ErrorText = SocketSubsystem->GetSocketError(Error);
			CloseSocket(FString::Printf(TEXT("receive failed: %s"), *ErrorText));
			ReportError(TEXT("connection_error"), Stats.LastError);
			return;
		}
		if (BytesRead <= 0)
		{
			CloseSocket(TEXT("session disconnected"));
			ReportError(TEXT("connection_error"), TEXT("session disconnected"));
			return;
		}

		Stats.BytesReceived += BytesRead;
		Pending.Append(Buffer, BytesRead);
		ConsumePending();

		if (Socket == nullptr)
		{
			return;
		}
		if (BytesRead < ReadBufferBytes)
		{
			return;
		}
	}
}

void FSessionClient::ConsumePending()
{
	auto FindNewline = [this]() -> int32
	{
		for (int32 Index = 0; Index < Pending.Num(); ++Index)
		{
			if (Pending[Index] == static_cast<uint8>('\n'))
			{
				return Index;
			}
		}
		return INDEX_NONE;
	};

	for (;;)
	{
		const int32 Newline = FindNewline();

		if (bDiscardingOversized)
		{
			if (Newline == INDEX_NONE)
			{
				Pending.Reset();
				return;
			}
			Pending.RemoveAt(0, Newline + 1);
			bDiscardingOversized = false;
			continue;
		}

		if (Newline == INDEX_NONE)
		{
			if (Pending.Num() > MaxLineBytes)
			{
				++Stats.OversizedLines;
				Stats.LastError = TEXT("session line exceeded the 256 KiB cap");
				bDiscardingOversized = true;
				Pending.Reset();
			}
			return;
		}

		if (Newline > MaxLineBytes)
		{
			++Stats.OversizedLines;
			Pending.RemoveAt(0, Newline + 1);
			continue;
		}

		TArray<uint8> LineBytes;
		if (Newline > 0)
		{
			LineBytes.Append(Pending.GetData(), Newline);
		}
		Pending.RemoveAt(0, Newline + 1);

		FString Line;
		if (LineBytes.Num() > 0)
		{
			const FUTF8ToTCHAR Converter(
				reinterpret_cast<const ANSICHAR*>(LineBytes.GetData()), LineBytes.Num());
			Line = FString(Converter.Length(), Converter.Get());
		}
		Line.TrimStartAndEndInline();
		if (!Line.IsEmpty())
		{
			HandleLine(Line);
		}
	}
}

void FSessionClient::HandleLine(const FString& Line)
{
	++Stats.MessagesReceived;

	TSharedPtr<FJsonObject> Object;
	const TSharedRef<TJsonReader<>> Reader = TJsonReaderFactory<>::Create(Line);
	if (!FJsonSerializer::Deserialize(Reader, Object) || !Object.IsValid())
	{
		ReportError(TEXT("bad_message"), TEXT("invalid session json"));
		return;
	}

	const FString TypeField(TEXT("type"));
	FString Type;
	if (!Object->TryGetStringField(TypeField, Type))
	{
		ReportError(TEXT("bad_message"), TEXT("session message has no type"));
		return;
	}

	if (Type == TEXT("welcome"))
	{
		const FString ProtocolField(TEXT("protocol"));
		const TSharedPtr<FJsonValue> ProtocolValue = Object->TryGetField(ProtocolField);
		if (ProtocolValue.IsValid() && ProtocolValue->Type == EJson::Number
			&& ProtocolValue->AsNumber() != ProtocolVersion)
		{
			ReportError(TEXT("protocol_error"), TEXT("the session server speaks a different protocol"));
			CloseSocket(TEXT("protocol mismatch"));
		}
		return;
	}

	if (Type == TEXT("state"))
	{
		FSessionState State;
		FString Error;
		if (!ParseState(*Object, State, Error))
		{
			ReportError(TEXT("bad_state"), Error);
			return;
		}
		++Stats.StateMessages;
		OnState.ExecuteIfBound(State);
		return;
	}

	if (Type == TEXT("terminal.frame"))
	{
		FTerminalFrame Frame;
		FString Error;
		if (!ParseTerminalFrame(*Object, Frame, Error))
		{
			ReportError(TEXT("bad_frame"), Error);
			return;
		}
		++Stats.TerminalFrames;
		OnTerminalFrame.ExecuteIfBound(Frame);
		return;
	}

	if (Type == TEXT("close.result"))
	{
		FSessionCloseResult Result;
		FString Error;
		if (!ParseCloseResult(*Object, Result, Error))
		{
			ReportError(TEXT("bad_close_result"), Error);
			return;
		}
		++Stats.CloseResults;
		OnClose.ExecuteIfBound(Result);
		return;
	}

	if (Type == TEXT("error"))
	{
		FString Code;
		FString Message;
		const FString CodeField(TEXT("code"));
		const FString MessageField(TEXT("message"));
		Object->TryGetStringField(CodeField, Code);
		Object->TryGetStringField(MessageField, Message);
		ReportError(Code.IsEmpty() ? TEXT("session_error") : Code,
			Message.IsEmpty() ? TEXT("session error") : Message);
		return;
	}

	// qaz.* and vera.* messages belong to other windows in this same protocol.
	// The terminal client ignores them deliberately; it does not guess.
}

void FSessionClient::CloseSocket(const FString& Reason)
{
	if (Socket == nullptr)
	{
		bHelloSent = false;
		return;
	}

	Socket->Close();
	if (ISocketSubsystem* SocketSubsystem = ISocketSubsystem::Get(PLATFORM_SOCKETSUBSYSTEM))
	{
		SocketSubsystem->DestroySocket(Socket);
	}
	Socket = nullptr;
	bHelloSent = false;
	Pending.Reset();
	bDiscardingOversized = false;
	Stats.LastError = Reason;

	UE_LOG(LogVeraSession, Log, TEXT("session closed: %s"), *Reason);
	OnConnectionChanged.ExecuteIfBound(false);
}

void FSessionClient::ReportError(const FString& Code, const FString& Message)
{
	++Stats.Errors;
	Stats.LastError = FString::Printf(TEXT("%s: %s"), *Code, *Message);
	UE_LOG(LogVeraSession, Warning, TEXT("%s: %s"), *Code, *Message);
	OnError.ExecuteIfBound(Code, Message);
}

void FSessionClient::BootComplete()
{
	if (!EnsureReady()) { return; }
	SendObject(MakeIntent(TEXT("boot_complete")));
}

void FSessionClient::Login(const FString& Profile)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeIntent(TEXT("login"));
	Message->SetStringField(TEXT("profile"), Profile);
	SendObject(Message);
}

void FSessionClient::Launch(const FString& App)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeIntent(TEXT("launch"));
	Message->SetStringField(TEXT("app"), App);
	SendObject(Message);
}

void FSessionClient::CloseWindow(const FString& Window)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeIntent(TEXT("close"));
	Message->SetStringField(TEXT("window"), Window);
	SendObject(Message);
}

void FSessionClient::MoveWindow(const FString& Window, int32 X, int32 Y)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeIntent(TEXT("move"));
	Message->SetStringField(TEXT("window"), Window);
	Message->SetNumberField(TEXT("x"), X);
	Message->SetNumberField(TEXT("y"), Y);
	SendObject(Message);
}

void FSessionClient::ResizeWindow(const FString& Window, int32 X, int32 Y, int32 W, int32 H)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeIntent(TEXT("resize"));
	Message->SetStringField(TEXT("window"), Window);
	Message->SetNumberField(TEXT("x"), X);
	Message->SetNumberField(TEXT("y"), Y);
	Message->SetNumberField(TEXT("w"), W);
	Message->SetNumberField(TEXT("h"), H);
	SendObject(Message);
}

void FSessionClient::Logout()
{
	if (!EnsureReady()) { return; }
	SendObject(MakeIntent(TEXT("logout")));
}

void FSessionClient::Shutdown()
{
	if (!EnsureReady()) { return; }
	SendObject(MakeIntent(TEXT("shutdown")));
}

void FSessionClient::SendTerminalInput(const FString& Window, const TArray<uint8>& Data)
{
	if (!EnsureReady()) { return; }
	TSharedRef<FJsonObject> Message = MakeShared<FJsonObject>();
	Message->SetStringField(TEXT("type"), TEXT("terminal.input"));
	Message->SetStringField(TEXT("window"), Window);
	Message->SetStringField(TEXT("data"), FBase64::Encode(Data));
	SendObject(Message);
}

void FSessionClient::SendTerminalResize(const FString& Window, int32 Rows, int32 Cols)
{
	if (!EnsureReady()) { return; }
	if (Rows < 1 || Cols < 1)
	{
		Stats.LastError = TEXT("terminal.resize: rows and cols must be positive");
		return;
	}
	TSharedRef<FJsonObject> Message = MakeShared<FJsonObject>();
	Message->SetStringField(TEXT("type"), TEXT("terminal.resize"));
	Message->SetStringField(TEXT("window"), Window);
	Message->SetNumberField(TEXT("rows"), Rows);
	Message->SetNumberField(TEXT("cols"), Cols);
	SendObject(Message);
}
