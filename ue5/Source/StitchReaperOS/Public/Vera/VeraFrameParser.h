#pragma once

#include "CoreMinimal.h"

#include "Vera/VeraTypes.h"

/**
 * Strict reader for one newline-delimited protocol v2 frame.
 *
 * Wire shape, exactly as vera_bishop emits it:
 *
 *   {"v":2,"op":"move","tx":3.1,"ty":2.0,"speed":1.35,"x":1.2,"y":1.4,
 *    "facing":32.1,"pose":"walk",
 *    "bones":{"Neck":[rx,ry,rz],...},
 *    "face":{"Jaw":{"r":[rx,ry,rz],"t":[..],"s":[..]},...},
 *    "detail":{"Clavicle_L":[..],...,"Skirt_R_3":[..]}}
 *
 * Rules that the checked-in fixture depends on:
 *
 *  - `bones` is required and must be an object of three-number arrays.
 *  - `face` and `detail` are optional. A frame without `detail` parses and
 *    leaves the ten detail bones at rest.
 *  - Unknown top-level keys (the fixture's `fixture` metadata, for example),
 *    unknown face channels and unknown bones are not fatal.
 *  - Counts are not asserted here. The fixture test asserts 39/7/10; this
 *    parser asserts shape, so a partial body frame still parses.
 *  - `v` may be omitted (the fixture omits it); if present it must be 2.
 *
 * A failed parse never mutates OutFrame and always fills OutError with the
 * field and bone that failed, so the protocol client can reject one line and
 * keep the connection open.
 */
class STITCHREAPEROS_API FVeraFrameParser
{
public:
	/** Hard cap for one line, matching the protocol client's framing cap. */
	static constexpr int32 MaxLineBytes = 64 * 1024;

	/** Cap per bone block, so a 64 KiB line cannot allocate unbounded maps. */
	static constexpr int32 MaxBlockEntries = 256;

	/**
	 * Parse one line. Returns false and fills OutError on malformed input;
	 * OutFrame is untouched in that case.
	 */
	static bool ParseLine(const FString& Line, FVeraFrame& OutFrame, FString& OutError);
};
