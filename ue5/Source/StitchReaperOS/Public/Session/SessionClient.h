#pragma once

#include "CoreMinimal.h"

#include "Session/SessionTypes.h"
#include "Terminal/TerminalTypes.h"

class FJsonObject;
class FSocket;

DECLARE_DELEGATE_OneParam(FSessionStateReceived, const FSessionState&);
DECLARE_DELEGATE_OneParam(FSessionTerminalFrameReceived, const FTerminalFrame&);
DECLARE_DELEGATE_OneParam(FSessionCloseReceived, const FSessionCloseResult&);
DECLARE_DELEGATE_TwoParams(FSessionErrorReceived, const FString& /*Code*/, const FString& /*Message*/);
DECLARE_DELEGATE_OneParam(FSessionConnectionChanged, bool /*bConnected*/);

/**
 * The UE5 half of the existing Python session bridge.
 *
 * This is deliberately not a second terminal. stitchreaperos.session owns the
 * PTY, the shell, ANSI parsing, window state and login; this client connects to
 * the endpoint file, authenticates with the same hello, forwards terminal input
 * and resize bytes, and hands parsed frames to FTerminalScreen.
 *
 * Wire protocol (stitchreaperos.session.protocol, version 1), one JSON object
 * per line over loopback TCP:
 *
 *   client -> {"type":"hello","protocol":1,"token":"...","client":"unreal"}
 *   client -> {"type":"intent","name":"login","profile":"default"}
 *   client -> {"type":"terminal.input","window":"win-1","data":"<base64>"}
 *   client -> {"type":"terminal.resize","window":"win-1","rows":30,"cols":100}
 *   server -> {"type":"welcome",...}, {"type":"state",...},
 *             {"type":"terminal.frame",...}, {"type":"close.result",...},
 *             {"type":"error","code":"...","message":"..."}
 *
 * The endpoint path is STITCHREAPEROS_ENDPOINT when set, otherwise
 * ~/.stitchreaperos/session.endpoint. Only 127.0.0.1 is ever contacted.
 *
 * There is no automatic reconnect: the Godot client treats a drop as a visible
 * error and offers Retry, and parity matters more than a hidden retry loop.
 * Call Connect() again to retry.
 *
 * Threading: game thread only. Tick() does non-blocking reads; delegates run on
 * the game thread during Tick/Connect/Disconnect. This source has not been
 * compiled; see ue5/Source/README.md.
 */
class STITCHREAPEROS_API FSessionClient
{
public:
	FSessionClient() = default;
	~FSessionClient();

	FSessionClient(const FSessionClient&) = delete;
	FSessionClient& operator=(const FSessionClient&) = delete;

	/** Override the endpoint path; empty restores the environment/default. */
	void SetEndpointPath(const FString& InPath) { EndpointPath = InPath; }
	void SetClientName(const FString& InName) { ClientName = InName; }

	/**
	 * Load the endpoint, connect to it and send hello. Returns false and reports
	 * a connection_error when the endpoint is missing or the socket fails.
	 */
	bool Connect();

	/** Close the socket. Does not send logout; the server logs out on drop. */
	void Disconnect();

	/** Read and dispatch whatever arrived. Safe to call every frame. */
	void Tick();

	bool IsConnected() const { return Socket != nullptr; }
	bool HasHello() const { return bHelloSent; }
	const FSessionEndpoint& GetEndpoint() const { return Endpoint; }
	const FSessionStats& GetStats() const { return Stats; }

	// Intents. These no-op with Stats.LastError when not connected.
	void BootComplete();
	void Login(const FString& Profile = TEXT("default"));
	void Launch(const FString& App);
	void CloseWindow(const FString& Window);
	void MoveWindow(const FString& Window, int32 X, int32 Y);
	void ResizeWindow(const FString& Window, int32 X, int32 Y, int32 W, int32 H);
	void Logout();
	void Shutdown();

	/** Raw terminal bytes, base64 on the wire, exactly like the Godot client. */
	void SendTerminalInput(const FString& Window, const TArray<uint8>& Data);

	/** PTY resize request; rejected locally when rows or cols are not positive. */
	void SendTerminalResize(const FString& Window, int32 Rows, int32 Cols);

	FSessionStateReceived OnState;
	FSessionTerminalFrameReceived OnTerminalFrame;
	FSessionCloseReceived OnClose;
	FSessionErrorReceived OnError;
	FSessionConnectionChanged OnConnectionChanged;

private:
	bool LoadEndpoint(FString& OutError);
	bool EnsureReady();
	bool SendObject(const TSharedRef<FJsonObject>& Message);
	void ReadAvailable();
	void ConsumePending();
	void HandleLine(const FString& Line);
	void CloseSocket(const FString& Reason);
	void ReportError(const FString& Code, const FString& Message);

	FString EndpointPath;
	FString ClientName = TEXT("unreal");
	FSessionEndpoint Endpoint;
	FSessionStats Stats;

	FSocket* Socket = nullptr;
	bool bHelloSent = false;
	bool bDiscardingOversized = false;
	TArray<uint8> Pending;
};
