#pragma once

#include "CoreMinimal.h"

/** Session phases, matching stitchreaperos.session.state.Phase. */
enum class ESessionPhase : uint8
{
	Unknown,
	Booting,
	Login,
	Desktop,
	Exiting,
};

struct FSessionWindow
{
	FString Id;
	FString App;
	int32 X = 0;
	int32 Y = 0;
	int32 W = 0;
	int32 H = 0;
	int32 Z = 1;
};

/** The authoritative snapshot sent as {"type":"state", ...}. */
struct FSessionState
{
	ESessionPhase Phase = ESessionPhase::Unknown;
	FString Profile;
	TArray<FSessionWindow> Windows;
	TArray<FString> Dock;
	FString LastApp;
};

/** One {"type":"close.result", ...} message. */
struct FSessionCloseResult
{
	FString Window;
	FString App;
	FString Method;
	int32 ExitStatus = 0;
	bool bClean = false;
};

/**
 * The session endpoint file written by the Python server:
 * {"port": 1234, "token": "...", "pid": 42}. The host is always loopback.
 */
struct FSessionEndpoint
{
	FString Host = TEXT("127.0.0.1");
	int32 Port = 0;
	FString Token;

	bool IsValid() const { return Port > 0 && Port <= 65535 && !Token.IsEmpty(); }
};

/** Counters for the terminal/session evidence, never a substitute for a test. */
struct FSessionStats
{
	int64 BytesReceived = 0;
	int64 MessagesReceived = 0;
	int64 StateMessages = 0;
	int64 TerminalFrames = 0;
	int64 CloseResults = 0;
	int64 Errors = 0;
	int64 OversizedLines = 0;
	int64 Connections = 0;

	FString LastError;
};
