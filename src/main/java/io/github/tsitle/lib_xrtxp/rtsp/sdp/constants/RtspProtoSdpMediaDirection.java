package io.github.tsitle.lib_xrtxp.rtsp.sdp.constants;

public enum RtspProtoSdpMediaDirection {

	/** Client can only receive media */
	RECVONLY,
	/** Client can only send media (e.g. audio backchannel) */
	SENDONLY,
	/** Server did not specify media direction */
	DONTKNOW

}
