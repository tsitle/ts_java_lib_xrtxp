package io.github.tsitle.lib_xrtxp.packets.rtcp;

import io.github.tsitle.lib_xrtxp.common.buffers.BufferExt;
import io.github.tsitle.lib_xrtxp.common.types.TimestampEpoch;
import io.github.tsitle.lib_xrtxp.rtsp.exceptions.RtspProtoNumberRangeException;
import io.github.tsitle.lib_xrtxp.rtsp.ids.RtspProtoIdXsrc;
import io.github.tsitle.lib_xrtxp.rtsp.misctypes.RtspProtoRtpSeqNr;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecvReportTest {

	@Test
	void decodeRrInnerBlocks() throws RtspProtoNumberRangeException {
		final RtspProtoIdXsrc senderSsrc = RtspProtoIdXsrc.of( 0x4005b90d);
		final RtspProtoIdXsrc subStreamSsrc1 = RtspProtoIdXsrc.of( 0x2005b90a);
		final RtspProtoIdXsrc subStreamSsrc2 = RtspProtoIdXsrc.of( 0x2005b90b);
		final RtspProtoIdXsrc subStreamSsrc3 = RtspProtoIdXsrc.of( 0x2005b90c);
		final RtspProtoRtpSeqNr highestSeqNr1 = RtspProtoRtpSeqNr.withOverflow(0x247b);
		final RtspProtoRtpSeqNr highestSeqNr2 = RtspProtoRtpSeqNr.withOverflow(0x147a);
		final RtspProtoRtpSeqNr highestSeqNr3 = RtspProtoRtpSeqNr.withOverflow(0x047b);
		final int bdLsr = 0x194a15df;
		final int bdDlsr = 0x00002f68;
		final double DLSR_IN_SECONDS_FACTOR = 65536.0;

		RtcpInnerRecpReportBlock rrBlock1 = new RtcpInnerRecpReportBlock(
				1,
				subStreamSsrc1,
				(byte)0x00,
				0x000000,
				(short)0x0000,
				highestSeqNr1,
				0x00000009,
				bdLsr,
				bdDlsr / DLSR_IN_SECONDS_FACTOR
			);
		RtcpInnerRecpReportBlock rrBlock2 = new RtcpInnerRecpReportBlock(
				2,
				subStreamSsrc2,
				(byte)0x80,
				0xFFFFFF,
				(short)0x0006,
				highestSeqNr2,
				0x20000009,
				0,
				0.0
			);
		RtcpInnerRecpReportBlock rrBlock3 = new RtcpInnerRecpReportBlock(
				3,
				subStreamSsrc3,
				(byte)0x50,
				-100000000,
				(short)0x1006,
				highestSeqNr3,
				0x40000009,
				0,
				0.0
			);

		RtcpPacketRR orgRrPacket = new RtcpPacketRR(
				senderSsrc,
				List.of(rrBlock1, rrBlock2, rrBlock3)
			);
		BufferExt orgRrBe = new BufferExt();
		orgRrPacket.copyRawPacketDataInto(orgRrBe);

		TimestampEpoch receivedAt = TimestampEpoch.ofEpochNsUnsigned64bit(1785174730272483685L);

		// ------------------------------------------------

		RtcpPacketHeader decodedRtcpHeader = new RtcpPacketHeader(orgRrBe);
		RtcpPacketRR decodedRrPacket = new RtcpPacketRR(decodedRtcpHeader, orgRrBe);

		assertEquals(senderSsrc, decodedRrPacket.getSsrcSender());
		assertEquals(3, decodedRrPacket.getItemsCount());

		for (int itemNr = 1; itemNr <= decodedRrPacket.getItemsCount(); itemNr++) {
			Optional<RtcpInnerRecpReportBlock> optDecodedRrBlock = decodedRrPacket.getRecpReportBlock(itemNr);
			RtcpInnerRecpReportBlock decodedRrBlock = optDecodedRrBlock.orElseThrow();

			assertEquals(itemNr, decodedRrBlock.getItemNr());
			if (itemNr == 1) {
				assertEquals(subStreamSsrc1, decodedRrBlock.getSsrcSource());
				assertEquals(0, decodedRrBlock.getCumLost());
				assertEquals(0.0, decodedRrBlock.getFractionLostPercent());
				assertEquals(0, decodedRrBlock.getExtHighestSeqNr_rolloverCounter());
				assertEquals(highestSeqNr1, decodedRrBlock.getExtHighestSeqNr_sequNr());
				assertEquals(9, decodedRrBlock.getJitter());

				Optional<Long> tmpOptRttMs = decodedRrBlock.getRoundTripTimeMillis(receivedAt);
				assertTrue(tmpOptRttMs.isPresent());
				assertEquals(2L, tmpOptRttMs.get());
			} else if (itemNr == 2) {
				assertEquals(subStreamSsrc2, decodedRrBlock.getSsrcSource());
				assertEquals(8388607, decodedRrBlock.getCumLost());
				assertEquals("0.502", String.format("%.3f", decodedRrBlock.getFractionLostPercent()).replace(",", "."));
				assertEquals(6, decodedRrBlock.getExtHighestSeqNr_rolloverCounter());
				assertEquals(highestSeqNr2, decodedRrBlock.getExtHighestSeqNr_sequNr());
				assertEquals(536870921, decodedRrBlock.getJitter());
			} else {
				assertEquals(subStreamSsrc3, decodedRrBlock.getSsrcSource());
				assertEquals(-8388608, decodedRrBlock.getCumLost());
				assertEquals("0.314", String.format("%.3f", decodedRrBlock.getFractionLostPercent()).replace(",", "."));
				assertEquals(4102, decodedRrBlock.getExtHighestSeqNr_rolloverCounter());
				assertEquals(highestSeqNr3, decodedRrBlock.getExtHighestSeqNr_sequNr());
				assertEquals(1073741833, decodedRrBlock.getJitter());
			}
		}
	}

}
