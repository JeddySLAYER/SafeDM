package com.safedmmobile.dns

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.safedmmobile.R
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

class SafeDMDnsProtectionService : VpnService() {
  private var vpnInterface: ParcelFileDescriptor? = null
  private var worker: Thread? = null
  private val stopping = AtomicBoolean(false)
  private var blockedDomains: Set<String> = emptySet()

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    blockedDomains = (intent?.getStringArrayListExtra(EXTRA_BLOCKED_DOMAINS) ?: arrayListOf()).toSet()
    if (vpnInterface != null) return START_STICKY
    stopping.set(false)
    createNotificationChannel()
    startForeground(NOTIFICATION_ID, buildNotification())
    vpnInterface = Builder()
      .setSession("SafeDM DNS")
      .addAddress("10.0.0.2", 32)
      .addRoute("10.0.0.1", 32)
      .addDnsServer("10.0.0.1")
      .setBlocking(true)
      .establish()
    isRunning = vpnInterface != null
    if (vpnInterface == null) {
      stopSelf()
      return START_NOT_STICKY
    }
    worker = Thread(::runDnsLoop, "SafeDM-DNS")
    worker?.start()
    return START_STICKY
  }

  override fun onDestroy() {
    stopping.set(true)
    worker?.interrupt()
    vpnInterface?.close()
    vpnInterface = null
    isRunning = false
    super.onDestroy()
  }

  private fun runDnsLoop() {
    val descriptor = vpnInterface ?: return
    val input = FileInputStream(descriptor.fileDescriptor)
    val output = FileOutputStream(descriptor.fileDescriptor)
    val packet = ByteArray(32767)
    try {
      while (!stopping.get()) {
        val length = input.read(packet)
        if (length <= 0) continue
        val query = DnsPacket.parse(packet, length) ?: continue
        if (query.destinationPort != 53) continue
        val response = if (query.isBlocked(blockedDomains)) {
          DnsPacket.blockedResponse(query)
        } else {
          forwardToUpstream(query)
        }
        output.write(response)
      }
    } catch (_: Exception) {
      if (!stopping.get()) stopSelf()
    } finally {
      input.close()
      output.close()
    }
  }

  private fun forwardToUpstream(query: DnsPacket): ByteArray {
    DatagramSocket().use { socket ->
      protect(socket)
      val address = InetAddress.getByName(UPSTREAM_DNS)
      val outgoing = DatagramPacket(query.dnsPayload, query.dnsPayload.size, address, 53)
      socket.soTimeout = 2500
      socket.send(outgoing)
      val buffer = ByteArray(4096)
      val incoming = DatagramPacket(buffer, buffer.size)
      socket.receive(incoming)
      return query.wrapResponse(incoming.data.copyOf(incoming.length))
    }
  }

  private fun buildNotification(): Notification =
    NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle("Protection DNS SafeDM")
      .setContentText("Les domaines sont vérifiés localement.")
      .setSmallIcon(R.mipmap.ic_launcher)
      .setOngoing(true)
      .build()

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
      NotificationChannel(CHANNEL_ID, "Protection DNS", NotificationManager.IMPORTANCE_LOW),
    )
  }

  companion object {
    const val EXTRA_BLOCKED_DOMAINS = "blocked_domains"
    const val CHANNEL_ID = "safedm_dns_protection"
    const val NOTIFICATION_ID = 7442
    const val UPSTREAM_DNS = "1.1.1.1"
    @Volatile var isRunning: Boolean = false
  }
}

private data class DnsPacket(
  val original: ByteArray,
  val ipHeaderLength: Int,
  val sourceAddress: ByteArray,
  val destinationAddress: ByteArray,
  val sourcePort: Int,
  val destinationPort: Int,
  val dnsPayload: ByteArray,
  val questionName: String,
) {
  fun isBlocked(blocked: Set<String>): Boolean =
    blocked.any { questionName == it || questionName.endsWith(".$it") }

  fun wrapResponse(payload: ByteArray): ByteArray = buildIpUdpPacket(
    sourceAddress = destinationAddress,
    destinationAddress = sourceAddress,
    sourcePort = destinationPort,
    destinationPort = sourcePort,
    payload = payload,
  )

  companion object {
    fun parse(packet: ByteArray, length: Int): DnsPacket? {
      if (length < 28 || (packet[0].toInt() ushr 4) != 4) return null
      val headerLength = (packet[0].toInt() and 0x0f) * 4
      if (length < headerLength + 8) return null
      val protocol = packet[9].toInt() and 0xff
      if (protocol != 17) return null
      val source = packet.copyOfRange(12, 16)
      val destination = packet.copyOfRange(16, 20)
      val udpOffset = headerLength
      val sourcePort = unsignedShort(packet, udpOffset)
      val destinationPort = unsignedShort(packet, udpOffset + 2)
      val payload = packet.copyOfRange(udpOffset + 8, length)
      val name = parseQuestionName(payload) ?: return null
      return DnsPacket(packet.copyOf(length), headerLength, source, destination, sourcePort, destinationPort, payload, name)
    }

    fun blockedResponse(query: DnsPacket): ByteArray {
      val dns = query.dnsPayload.copyOf()
      dns[2] = (dns[2].toInt() or 0x80).toByte()
      dns[3] = (dns[3].toInt() or 0x03).toByte()
      return query.wrapResponse(dns)
    }

    private fun parseQuestionName(payload: ByteArray): String? {
      if (payload.size < 13) return null
      var index = 12
      val labels = mutableListOf<String>()
      while (index < payload.size) {
        val size = payload[index++].toInt() and 0xff
        if (size == 0) break
        if (size > 63 || index + size > payload.size) return null
        labels.add(payload.copyOfRange(index, index + size).toString(Charsets.US_ASCII).lowercase())
        index += size
      }
      return labels.takeIf { it.isNotEmpty() }?.joinToString(".")
    }

    private fun buildIpUdpPacket(
      sourceAddress: ByteArray,
      destinationAddress: ByteArray,
      sourcePort: Int,
      destinationPort: Int,
      payload: ByteArray,
    ): ByteArray {
      val packet = ByteArray(20 + 8 + payload.size)
      packet[0] = 0x45
      packet[2] = ((packet.size ushr 8) and 0xff).toByte()
      packet[3] = (packet.size and 0xff).toByte()
      packet[8] = 64
      packet[9] = 17
      sourceAddress.copyInto(packet, 12)
      destinationAddress.copyInto(packet, 16)
      packet[20] = (sourcePort ushr 8).toByte()
      packet[21] = sourcePort.toByte()
      packet[22] = (destinationPort ushr 8).toByte()
      packet[23] = destinationPort.toByte()
      val udpLength = 8 + payload.size
      packet[24] = (udpLength ushr 8).toByte()
      packet[25] = udpLength.toByte()
      payload.copyInto(packet, 28)
      val udpChecksum = checksum(packet, 12, 8, 20, udpLength)
      packet[26] = (udpChecksum ushr 8).toByte()
      packet[27] = udpChecksum.toByte()
      val ipChecksum = checksum(packet, 0, 20, -1, 0)
      packet[10] = (ipChecksum ushr 8).toByte()
      packet[11] = ipChecksum.toByte()
      return packet
    }

    private fun checksum(packet: ByteArray, start: Int, length: Int, payloadStart: Int, payloadLength: Int): Int {
      var sum = 0L
      fun add(offset: Int) {
        sum += ((packet[offset].toInt() and 0xff) shl 8) or (packet[offset + 1].toInt() and 0xff)
      }
      var offset = start
      while (offset < start + length) {
        if (!(payloadStart == -1 && (offset == 10 || offset == 11))) add(offset)
        offset += 2
      }
      if (payloadStart >= 0) {
        add(12); add(14); add(16); add(18)
        sum += 17 + payloadLength
        offset = payloadStart
        while (offset + 1 < payloadStart + payloadLength) { add(offset); offset += 2 }
        if (offset < payloadStart + payloadLength) sum += (packet[offset].toInt() and 0xff) shl 8
      }
      while (sum ushr 16 != 0L) sum = (sum and 0xffff) + (sum ushr 16)
      return sum.toInt().inv() and 0xffff
    }

    private fun unsignedShort(bytes: ByteArray, offset: Int): Int =
      ((bytes[offset].toInt() and 0xff) shl 8) or (bytes[offset + 1].toInt() and 0xff)
  }
}
