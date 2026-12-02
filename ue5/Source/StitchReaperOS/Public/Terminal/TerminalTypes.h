#pragma once

#include "CoreMinimal.h"
#include "Templates/EnumClassFlags.h"

/**
 * Attribute bits, matching stitchreaperos.session.frames.FLAG_BITS.
 *
 * Unknown bits from a newer producer are masked off by the session client
 * rather than rejected, so adding an attribute does not break this reader.
 */
enum class ETerminalFlags : uint8
{
	None = 0,
	Bold = 1 << 0,
	Dim = 1 << 1,
	Italic = 1 << 2,
	Underline = 1 << 3,
	Blink = 1 << 4,
	Reverse = 1 << 5,
	Strike = 1 << 6,
};
ENUM_CLASS_FLAGS(ETerminalFlags)

/**
 * A colour exactly as the Python screen stores it: unset, an xterm palette
 * index 0-255, or a 24-bit RGB triple. The Slate renderer owns the actual
 * palette; this model never guesses a colour.
 */
struct FTerminalColor
{
	bool bSet = false;
	bool bIndexed = false;
	uint8 Index = 0;
	FColor Rgb = FColor(255, 255, 255);

	static FTerminalColor FromIndex(uint8 InIndex)
	{
		FTerminalColor Colour;
		Colour.bSet = true;
		Colour.bIndexed = true;
		Colour.Index = InIndex;
		return Colour;
	}

	static FTerminalColor FromRgb(uint8 R, uint8 G, uint8 B)
	{
		FTerminalColor Colour;
		Colour.bSet = true;
		Colour.Rgb = FColor(R, G, B);
		return Colour;
	}
};

struct FTerminalStyle
{
	FTerminalColor Foreground;
	FTerminalColor Background;
	ETerminalFlags Flags = ETerminalFlags::None;
};

/** A style-uniform span of text. A blank row has no runs at all. */
struct FTerminalRun
{
	FString Text;
	FTerminalStyle Style;
};

struct FTerminalCursor
{
	int32 Row = 0;
	int32 Col = 0;
	bool bVisible = true;
};

struct FTerminalDirtyRow
{
	int32 Row = 0;
	TArray<FTerminalRun> Runs;
};

/**
 * One "terminal.frame" message.
 *
 * The server sends dirty rows only, plus a full grid after a resize or a new
 * connection. Runs are already style-uniform: the ANSI parser lives in Python.
 */
struct FTerminalFrame
{
	FString Window;
	int32 Rows = 0;
	int32 Cols = 0;
	FTerminalCursor Cursor;
	TArray<FTerminalDirtyRow> DirtyRows;
};
