#include "Vera/VeraProtocolClient.h"

#include "Containers/StringConv.h"
#include "HAL/PlatformTime.h"
#include "IPAddress.h"
#include "SocketSubsystem.h"
#include "Sockets.h"
#include "Vera/VeraFrameParser.h"

DEFINE_LOG_CATEGORY_STATIC(LogVeraProtocol, Log, All);

namespace
{
constexpr int32 ReadBufferBytes = 16 * 1024;
constexpr int32 MaxReadsPerTick = 8;
} // namespace

FVeraProtocolClient::~FVeraProtocolClient()
{
	Stop();
}

void FVeraProtocolClient::Start(const FString& InHost, int32 InPort)
{
	Stop();

	Host = InHost.IsEmpty() ? TEXT("127.0.0.1") : InHost;
	Port = (InPort > 0 && InPort <= 65535) ? InPort : 8765;
	Stats = FVeraProtocolStats();
	NextReconnectSeconds = 0.0;
	bRunning = true;
	TryConnect();
}

void FVeraProtocolClient::Stop()
{
	bRunning = false;
	if (Socket != nullptr)
	{
		CloseSocket(TEXT("stopped"));
	}
	Pending.Reset();
	bDiscardingOversized = false;
}

void FVeraProtocolClient::SetReconnectDelay(double InSeconds)
{
	ReconnectDelaySeconds = FMath::Max(0.1, InSeconds);
}

void FVeraProtocolClient::Tick()
{
	if (!bRunning)
	{
		return;
	}

	if (Socket == nullptr)
	{
		if (FPlatformTime::Seconds() >= NextReconnectSeconds)
		{
			TryConnect();
		}
		return;
	}

	ReadAvailable();
}

bool FVeraProtocolClient::TryConnect()
{
	ISocketSubsystem* SocketSubsystem = ISocketSubsystem::Get(PLATFORM_SOCKETSUBSYSTEM);
	if (SocketSubsystem == nullptr)
	{
		Stats.LastError = TEXT("no socket subsystem on this platform");
		NextReconnectSeconds = FPlatformTime::Seconds() + ReconnectDelaySeconds;
		return false;
	}

	TSharedRef<FInternetAddr> Address = SocketSubsystem->CreateInternetAddr();
	bool bValidAddress = false;
	Address->SetIp(*Host, bValidAddress);
	if (!bValidAddress)
	{
		Stats.LastError = FString::Printf(TEXT("invalid host %s"), *Host);
		NextReconnectSeconds = FPlatformTime::Seconds() + ReconnectDelaySeconds;
		return false;
	}
	Address->SetPort(Port);

	FSocket* NewSocket = SocketSubsystem->CreateSocket(NAME_Stream, TEXT("VeraProtocolClient"), false);
	if (NewSocket == nullptr)
	{
		Stats.LastError = TEXT("could not create a stream socket");
		NextReconnectSeconds = FPlatformTime::Seconds() + ReconnectDelaySeconds;
		return false;
	}

	NewSocket->SetNoDelay(true);
	if (!NewSocket->Connect(*Address))
	{
		SocketSubsystem->DestroySocket(NewSocket);
		Stats.LastError = FString::Printf(TEXT("cannot connect to %s:%d"), *Host, Port);
		NextReconnectSeconds = FPlatformTime::Seconds() + ReconnectDelaySeconds;
		UE_LOG(LogVeraProtocol, Verbose, TEXT("%s"), *Stats.LastError);
		return false;
	}

	NewSocket->SetNonBlocking(true);
	Socket = NewSocket;
	Pending.Reset();
	bDiscardingOversized = false;
	NextReconnectSeconds = 0.0;
	++Stats.Connections;
	Stats.LastError.Reset();

	UE_LOG(LogVeraProtocol, Log, TEXT("connected to %s:%d"), *Host, Port);
	OnConnectionChanged.ExecuteIfBound(true);
	return true;
}

void FVeraProtocolClient::CloseSocket(const FString& Reason)
{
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

	Pending.Reset();
	bDiscardingOversized = false;
	Stats.LastError = Reason;
	NextReconnectSeconds = FPlatformTime::Seconds() + ReconnectDelaySeconds;

	UE_LOG(LogVeraProtocol, Log, TEXT("connection closed: %s"), *Reason);
	OnConnectionChanged.ExecuteIfBound(false);
}

void FVeraProtocolClient::ReadAvailable()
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
			return;
		}
		if (BytesRead <= 0)
		{
			CloseSocket(TEXT("peer closed the connection"));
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

void FVeraProtocolClient::ConsumePending()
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
			if (Pending.Num() > FVeraFrameParser::MaxLineBytes)
			{
				++Stats.OversizedLines;
				Stats.LastError = TEXT("line exceeded the 64 KiB cap");
				bDiscardingOversized = true;
				Pending.Reset();
			}
			return;
		}

		if (Newline > FVeraFrameParser::MaxLineBytes)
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
		HandleLine(LineBytes);
	}
}

void FVeraProtocolClient::HandleLine(const TArray<uint8>& LineBytes)
{
	FString Line;
	if (LineBytes.Num() > 0)
	{
		FUTF8ToTCHAR Converter(reinterpret_cast<const ANSICHAR*>(LineBytes.GetData()), LineBytes.Num());
		Line = FString(Converter.Length(), Converter.Get());
	}
	Line.TrimStartAndEndInline();
	if (Line.IsEmpty())
	{
		return;
	}

	++Stats.LinesReceived;

	FVeraFrame Frame;
	FString Error;
	if (!FVeraFrameParser::ParseLine(Line, Frame, Error))
	{
		++Stats.FramesRejected;
		Stats.LastError = Error;
		if (Stats.FramesRejected == 1 || Stats.FramesRejected % 100 == 0)
		{
			UE_LOG(LogVeraProtocol, Warning, TEXT("rejected frame %d: %s"),
				static_cast<int32>(Stats.FramesRejected), *Error);
		}
		return;
	}

	++Stats.FramesParsed;
	Stats.LastFrameSeconds = FPlatformTime::Seconds();
	OnFrame.ExecuteIfBound(Frame);
}
