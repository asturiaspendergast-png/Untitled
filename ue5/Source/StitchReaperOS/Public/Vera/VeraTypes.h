#pragma once

#include "CoreMinimal.h"

/**
 * One bone's Euler angles, in degrees, in the bone's local space.
 *
 * The Python rig emits XYZ order: the Godot avatar composes z * y * x. The UE
 * pose layer must use the same order; this struct only carries the numbers.
 */
struct FVeraBoneAngles
{
	FVector Degrees = FVector::ZeroVector;
};

/**
 * The three optional channels of a face bone.
 *
 * A channel that is absent from the frame has its bHas* flag false and must be
 * left at the rest pose. Rotation is degrees, translation is metres added to
 * the rest origin, and scale is the blink (an eye squashing shut).
 */
struct FVeraFaceChannels
{
	FVector RotationDegrees = FVector::ZeroVector;
	FVector Translation = FVector::ZeroVector;
	FVector Scale = FVector::OneVector;

	bool bHasRotation = false;
	bool bHasTranslation = false;
	bool bHasScale = false;
};

/**
 * One protocol v2 frame, as emitted by vera_bishop.
 *
 * Wire fields map as: v -> Version, tx/ty -> TargetX/TargetY, x/y ->
 * PositionX/PositionY, facing -> FacingDegrees. Positions and targets are the
 * protocol's map metres; the pose layer converts to Unreal centimetres. The
 * parser does not convert units, so a frame round-trips unchanged.
 *
 * Bones is the 39-bone body block. Face is the seven face bones. Detail is the
 * optional ten-bone detail block: bHasDetail false means those ten bones stay
 * at rest rather than at zero.
 */
struct FVeraFrame
{
	int32 Version = 2;
	FString Op;
	FString Pose = TEXT("idle");
	FString Text;

	double TargetX = 0.0;
	double TargetY = 0.0;
	double PositionX = 0.0;
	double PositionY = 0.0;
	double Speed = 0.0;
	double FacingDegrees = 0.0;
	double Pain = 0.0;

	TMap<FString, FVeraBoneAngles> Bones;
	TMap<FString, FVeraFaceChannels> Face;
	TMap<FString, FVeraBoneAngles> Detail;
	bool bHasDetail = false;
};
