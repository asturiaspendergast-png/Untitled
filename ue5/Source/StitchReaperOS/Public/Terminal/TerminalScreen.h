#pragma once

#include "CoreMinimal.h"

#include "Terminal/TerminalTypes.h"

/**
 * A terminal is a grid of styled runs, a cursor and a size. It is not a log.
 *
 * The Python session server owns the PTY and the ANSI parser; this class only
 * applies the frames it sends. Applying is atomic: a frame that fails
 * validation leaves the previous grid untouched, so a malformed message cannot
 * half-clear a working terminal.
 *
 * The screen binds itself to the first frame's window id. A frame for another
 * window is rejected, so a misrouted message cannot overwrite this terminal.
 *
 * Game-thread only. This is a plain class, not a UObject or a Slate widget;
 * the widget reads GetGrid()/GetCursor() and paints.
 */
class STITCHREAPEROS_API FTerminalScreen
{
public:
	static constexpr int32 MaxRows = 512;
	static constexpr int32 MaxCols = 512;

	/** Forget the window, the grid and the cursor. */
	void Clear();

	/** Apply one frame. Returns false and fills OutError without mutating. */
	bool ApplyFrame(const FTerminalFrame& Frame, FString& OutError);

	bool IsBound() const { return !WindowId.IsEmpty(); }
	const FString& GetWindowId() const { return WindowId; }
	int32 GetRows() const { return Rows; }
	int32 GetCols() const { return Cols; }
	const FTerminalCursor& GetCursor() const { return Cursor; }
	const TArray<TArray<FTerminalRun>>& GetGrid() const { return Grid; }

	/** Empty runs for an out-of-range row. */
	const TArray<FTerminalRun>& GetRow(int32 Row) const;

	/** Concatenated run text for one row; blank cells are not padded. */
	FString ToRowText(int32 Row) const;

	/** The whole screen as text, one line per row, matching the Godot helper. */
	FString ToText() const;

private:
	void Reset(int32 InRows, int32 InCols);

	FString WindowId;
	int32 Rows = 0;
	int32 Cols = 0;
	TArray<TArray<FTerminalRun>> Grid;
	FTerminalCursor Cursor;
};
