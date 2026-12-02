#include "Vera/VeraFrameParser.h"

#include "Dom/JsonObject.h"
#include "Dom/JsonValue.h"
#include "Serialization/JsonReader.h"
#include "Serialization/JsonSerializer.h"

namespace
{
bool Reject(FString& OutError, const FString& Message)
{
	OutError = Message;
	return false;
}

bool ReadNumberField(const FJsonObject& Object, const FString& Field, double& OutValue, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Object.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		return true;
	}
	if (Value->Type != EJson::Number)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected a number"), *Field));
	}
	const double Number = Value->AsNumber();
	if (!FMath::IsFinite(Number))
	{
		return Reject(OutError, FString::Printf(TEXT("%s: number is not finite"), *Field));
	}
	OutValue = Number;
	return true;
}

bool ReadStringField(const FJsonObject& Object, const FString& Field, FString& OutValue, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Object.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		return true;
	}
	if (Value->Type != EJson::String)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected a string"), *Field));
	}
	OutValue = Value->AsString();
	return true;
}

bool ReadVector3(const TSharedPtr<FJsonValue>& Value, const FString& Where, FVector& OutVector, FString& OutError)
{
	if (!Value.IsValid())
	{
		return Reject(OutError, FString::Printf(TEXT("%s: missing value"), *Where));
	}
	if (Value->Type != EJson::Array)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected [x, y, z]"), *Where));
	}

	const TArray<TSharedPtr<FJsonValue>>& Items = Value->AsArray();
	if (Items.Num() != 3)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected 3 numbers, found %d"), *Where, Items.Num()));
	}

	double Components[3] = {0.0, 0.0, 0.0};
	for (int32 Index = 0; Index < 3; ++Index)
	{
		const TSharedPtr<FJsonValue>& Item = Items[Index];
		if (!Item.IsValid() || Item->Type != EJson::Number)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: component %d is not a number"), *Where, Index));
		}
		const double Number = Item->AsNumber();
		if (!FMath::IsFinite(Number))
		{
			return Reject(OutError, FString::Printf(TEXT("%s: component %d is not finite"), *Where, Index));
		}
		Components[Index] = Number;
	}

	OutVector = FVector(Components[0], Components[1], Components[2]);
	return true;
}

bool ReadBoneBlock(const FJsonObject& Root, const FString& Field, bool bRequired,
	TMap<FString, FVeraBoneAngles>& OutBones, FString& OutError)
{
	const TSharedPtr<FJsonValue> Value = Root.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		if (!bRequired)
		{
			return true;
		}
		return Reject(OutError, FString::Printf(TEXT("%s: missing required object"), *Field));
	}
	if (Value->Type != EJson::Object)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected an object"), *Field));
	}

	const TSharedPtr<FJsonObject> Block = Value->AsObject();
	if (!Block.IsValid())
	{
		return Reject(OutError, FString::Printf(TEXT("%s: object is null"), *Field));
	}
	if (Block->Values.Num() > FVeraFrameParser::MaxBlockEntries)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: %d entries exceeds the %d cap"),
			*Field, Block->Values.Num(), FVeraFrameParser::MaxBlockEntries));
	}

	for (const TPair<FString, TSharedPtr<FJsonValue>>& Pair : Block->Values)
	{
		const FString Where = FString::Printf(TEXT("%s.%s"), *Field, *Pair.Key);
		FVector Degrees;
		if (!ReadVector3(Pair.Value, Where, Degrees, OutError))
		{
			return false;
		}
		FVeraBoneAngles Angles;
		Angles.Degrees = Degrees;
		OutBones.Add(Pair.Key, Angles);
	}
	return true;
}

bool ReadFaceBlock(const FJsonObject& Root, TMap<FString, FVeraFaceChannels>& OutFace, FString& OutError)
{
	const FString Field(TEXT("face"));
	const TSharedPtr<FJsonValue> Value = Root.TryGetField(Field);
	if (!Value.IsValid() || Value->Type == EJson::Null)
	{
		return true;
	}
	if (Value->Type != EJson::Object)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: expected an object"), *Field));
	}

	const TSharedPtr<FJsonObject> Block = Value->AsObject();
	if (!Block.IsValid())
	{
		return Reject(OutError, FString::Printf(TEXT("%s: object is null"), *Field));
	}
	if (Block->Values.Num() > FVeraFrameParser::MaxBlockEntries)
	{
		return Reject(OutError, FString::Printf(TEXT("%s: %d entries exceeds the %d cap"),
			*Field, Block->Values.Num(), FVeraFrameParser::MaxBlockEntries));
	}

	for (const TPair<FString, TSharedPtr<FJsonValue>>& Pair : Block->Values)
	{
		const FString Where = FString::Printf(TEXT("%s.%s"), *Field, *Pair.Key);
		if (!Pair.Value.IsValid() || Pair.Value->Type != EJson::Object)
		{
			return Reject(OutError, FString::Printf(TEXT("%s: expected an object"), *Where));
		}
		const TSharedPtr<FJsonObject> Channels = Pair.Value->AsObject();
		if (!Channels.IsValid())
		{
			return Reject(OutError, FString::Printf(TEXT("%s: object is null"), *Where));
		}

		FVeraFaceChannels Parsed;
		const FString RotationField(TEXT("r"));
		const TSharedPtr<FJsonValue> Rotation = Channels->TryGetField(RotationField);
		if (Rotation.IsValid() && Rotation->Type != EJson::Null)
		{
			if (!ReadVector3(Rotation, Where + TEXT(".r"), Parsed.RotationDegrees, OutError))
			{
				return false;
			}
			Parsed.bHasRotation = true;
		}

		const FString TranslationField(TEXT("t"));
		const TSharedPtr<FJsonValue> Translation = Channels->TryGetField(TranslationField);
		if (Translation.IsValid() && Translation->Type != EJson::Null)
		{
			if (!ReadVector3(Translation, Where + TEXT(".t"), Parsed.Translation, OutError))
			{
				return false;
			}
			Parsed.bHasTranslation = true;
		}

		const FString ScaleField(TEXT("s"));
		const TSharedPtr<FJsonValue> Scale = Channels->TryGetField(ScaleField);
		if (Scale.IsValid() && Scale->Type != EJson::Null)
		{
			if (!ReadVector3(Scale, Where + TEXT(".s"), Parsed.Scale, OutError))
			{
				return false;
			}
			Parsed.bHasScale = true;
		}

		OutFace.Add(Pair.Key, Parsed);
	}
	return true;
}
} // namespace

bool FVeraFrameParser::ParseLine(const FString& Line, FVeraFrame& OutFrame, FString& OutError)
{
	OutError.Reset();

	if (Line.Len() > MaxLineBytes)
	{
		return Reject(OutError, FString::Printf(TEXT("line is %d characters, cap is %d"),
			Line.Len(), MaxLineBytes));
	}

	const FString Trimmed = Line.TrimStartAndEnd();
	if (Trimmed.IsEmpty())
	{
		return Reject(OutError, TEXT("empty line"));
	}

	TSharedPtr<FJsonObject> Root;
	const TSharedRef<TJsonReader<>> Reader = TJsonReaderFactory<>::Create(Trimmed);
	if (!FJsonSerializer::Deserialize(Reader, Root) || !Root.IsValid())
	{
		return Reject(OutError, FString::Printf(TEXT("invalid JSON: %s"), *Reader->GetErrorMessage()));
	}

	FVeraFrame Parsed;

	// The fixture predates the explicit v field; absent means v2, present must
	// be v2. Anything else is a different protocol, not a frame to guess at.
	double Version = 2.0;
	if (!ReadNumberField(*Root, TEXT("v"), Version, OutError))
	{
		return false;
	}
	if (Version != 2.0)
	{
		return Reject(OutError, FString::Printf(
			TEXT("v: unsupported protocol version %s; this parser speaks v2"),
			*FString::SanitizeFloat(Version)));
	}

	if (!ReadStringField(*Root, TEXT("op"), Parsed.Op, OutError)) { return false; }
	if (!ReadStringField(*Root, TEXT("pose"), Parsed.Pose, OutError)) { return false; }
	if (!ReadStringField(*Root, TEXT("text"), Parsed.Text, OutError)) { return false; }

	if (!ReadNumberField(*Root, TEXT("tx"), Parsed.TargetX, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("ty"), Parsed.TargetY, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("x"), Parsed.PositionX, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("y"), Parsed.PositionY, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("speed"), Parsed.Speed, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("facing"), Parsed.FacingDegrees, OutError)) { return false; }
	if (!ReadNumberField(*Root, TEXT("pain"), Parsed.Pain, OutError)) { return false; }

	if (!ReadBoneBlock(*Root, TEXT("bones"), /*bRequired=*/true, Parsed.Bones, OutError))
	{
		return false;
	}
	if (!ReadFaceBlock(*Root, Parsed.Face, OutError))
	{
		return false;
	}

	const FString DetailField(TEXT("detail"));
	const TSharedPtr<FJsonValue> DetailValue = Root->TryGetField(DetailField);
	if (DetailValue.IsValid() && DetailValue->Type != EJson::Null)
	{
		if (!ReadBoneBlock(*Root, DetailField, /*bRequired=*/false, Parsed.Detail, OutError))
		{
			return false;
		}
		Parsed.bHasDetail = true;
	}

	OutFrame = MoveTemp(Parsed);
	return true;
}
