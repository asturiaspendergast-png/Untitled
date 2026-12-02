#include "Terminal/TerminalScreen.h"

namespace
{
const TArray<FTerminalRun> EmptyRow;

bool Reject(FString& OutError, const FString& Message)
{
	OutError = Message;
	return false;
}
} // namespace

void FTerminalScreen::Clear()
{
	WindowId.Reset();
	Rows = 0;
	Cols = 0;
	Grid.Reset();
	Cursor = FTerminalCursor();
}

void FTerminalScreen::Reset(int32 InRows, int32 InCols)
{
	Rows = FMath::Clamp(InRows, 0, MaxRows);
	Cols = FMath::Clamp(InCols, 0, MaxCols);
	Grid.Reset();
	Grid.SetNum(Rows);
	for (int32 Row = 0; Row < Rows; ++Row)
	{
		Grid[Row].Reset();
	}
	Cursor = FTerminalCursor();
}

bool FTerminalScreen::ApplyFrame(const FTerminalFrame& Frame, FString& OutError)
{
	OutError.Reset();

	if (Frame.Window.IsEmpty())
	{
		return Reject(OutError, TEXT("terminal.frame: missing window id"));
	}
	if (Frame.Rows < 1 || Frame.Rows > MaxRows)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: rows=%d outside 1..%d"), Frame.Rows, MaxRows));
	}
	if (Frame.Cols < 1 || Frame.Cols > MaxCols)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: cols=%d outside 1..%d"), Frame.Cols, MaxCols));
	}
	if (!WindowId.IsEmpty() && Frame.Window != WindowId)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: frame for %s, this screen owns %s"),
			*Frame.Window, *WindowId));
	}
	if (Frame.Cursor.Row < 0 || Frame.Cursor.Row >= Frame.Rows
		|| Frame.Cursor.Col < 0 || Frame.Cursor.Col >= Frame.Cols)
	{
		return Reject(OutError, FString::Printf(
			TEXT("terminal.frame: cursor (%d,%d) outside %dx%d"),
			Frame.Cursor.Row, Frame.Cursor.Col, Frame.Rows, Frame.Cols));
	}

	// A row cannot need more runs than it has cells: the encoder skips wide
	// tails and merges equal styles.
	for (const FTerminalDirtyRow& Dirty : Frame.DirtyRows)
	{
		if (Dirty.Row < 0 || Dirty.Row >= Frame.Rows)
		{
			return Reject(OutError, FString::Printf(
				TEXT("terminal.frame: dirty row %d outside 0..%d"),
				Dirty.Row, Frame.Rows - 1));
		}
		if (Dirty.Runs.Num() > Frame.Cols)
		{
			return Reject(OutError, FString::Printf(
				TEXT("terminal.frame: row %d has %d runs for %d columns"),
				Dirty.Row, Dirty.Runs.Num(), Frame.Cols));
		}
	}

	// Validation passed; commit.
	if (Frame.Rows != Rows || Frame.Cols != Cols)
	{
		Reset(Frame.Rows, Frame.Cols);
	}
	WindowId = Frame.Window;
	for (const FTerminalDirtyRow& Dirty : Frame.DirtyRows)
	{
		Grid[Dirty.Row] = Dirty.Runs;
	}
	Cursor = Frame.Cursor;
	return true;
}

const TArray<FTerminalRun>& FTerminalScreen::GetRow(int32 Row) const
{
	return (Row >= 0 && Row < Grid.Num()) ? Grid[Row] : EmptyRow;
}

FString FTerminalScreen::ToRowText(int32 Row) const
{
	FString Text;
	for (const FTerminalRun& Run : GetRow(Row))
	{
		Text += Run.Text;
	}
	return Text;
}

FString FTerminalScreen::ToText() const
{
	TArray<FString> Lines;
	Lines.Reserve(Rows);
	for (int32 Row = 0; Row < Rows; ++Row)
	{
		Lines.Add(ToRowText(Row));
	}
	return FString::Join(Lines, TEXT("\n"));
}
