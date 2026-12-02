#pragma once

#include "CoreMinimal.h"

#include "Vera/VeraTypes.h"

class FSocket;

/** Called for every frame that parsed. The reference is valid for the call only. */
DECLARE_DELEGATE_OneParam(FVeraFrameReceived, const FVeraFrame&);

/** Called when the loopback connection opens or closes. */
DECLARE_DELEGATE_OneParam(FVeraConnectionChanged, bool);

/** Counters for the evidence README and the protocol gate (PG-10..PG-12). */
struct FVeraProtocolStats
{
	int64 BytesReceived = 0;
	int64 LinesReceived = 0;
	int64 FramesParsed = 0;
	int64 FramesRejected = 0;
	int64 OversizedLines = 0;
	int64 Connections = 0;

	/** FPlatformTime::Seconds() of the last parsed frame; 0 before the first. */
	double LastFrameSeconds = 0.0;

	/** Last transport or parse error, cleared on a successful connect. */
	FString LastError;
};

/**
 * Loopback TCP client for the existing Python protocol server.
 *
 * vera_bishop.limbs.godot_bridge listens on 127.0.0.1:8765 and writes one JSON
 * object per line. This client connects to it, frames lines, parses each with
 * FVeraFrameParser, and reconnects when the socket drops.
 *
 * Behaviour that the Phase 1 acceptance criteria require:
 *
 *  - a malformed line is counted and dropped, and the connection stays open;
 *  - a line longer than 64 KiB is discarded up to its newline, then framing
 *    resumes, so one bad producer cannot exhaust memory;
 *  - a closed or reset socket is retried after ReconnectDelaySeconds;
 *  - nothing is sent, and nothing leaves the loopback interface.
 *
 * Threading: game thread only. Construct it on the game thread, call Tick()
 * from the owning actor's Tick, and bind delegates on the game thread. The
 * client owns no thread and no ticking infrastructure. It is a plain class,
 * not a UObject, so it can be unit-tested by a bare automation test.
 *
 * This source has not been compiled; see ue5/Source/README.md.
 */
class STITCHREAPEROS_API FVeraProtocolClient
{
public:
	FVeraProtocolClient() = default;
	~FVeraProtocolClient();

	FVeraProtocolClient(const FVeraProtocolClient&) = delete;
	FVeraProtocolClient& operator=(const FVeraProtocolClient&) = delete;

	/**
	 * Forget any previous session, reset the counters and connect once.
	 * Failure is not fatal: Tick() retries.
	 */
	void Start(const FString& InHost = TEXT("127.0.0.1"), int32 InPort = 8765);

	/** Close the socket and stop retrying. Safe to call more than once. */
	void Stop();

	/** Connect if needed, then read and dispatch whatever arrived. */
	void Tick();

	bool IsRunning() const { return bRunning; }
	bool IsConnected() const { return Socket != nullptr; }
	const FVeraProtocolStats& GetStats() const { return Stats; }

	/** Clamped to at least 0.1 s so a dead server cannot spin the game thread. */
	void SetReconnectDelay(double InSeconds);

	FVeraFrameReceived OnFrame;
	FVeraConnectionChanged OnConnectionChanged;

private:
	bool TryConnect();
	void CloseSocket(const FString& Reason);
	void ReadAvailable();
	void ConsumePending();
	void HandleLine(const TArray<uint8>& LineBytes);

	FString Host = TEXT("127.0.0.1");
	int32 Port = 8765;
	bool bRunning = false;

	FSocket* Socket = nullptr;
	TArray<uint8> Pending;
	bool bDiscardingOversized = false;

	double ReconnectDelaySeconds = 1.0;
	double NextReconnectSeconds = 0.0;

	FVeraProtocolStats Stats;
};
