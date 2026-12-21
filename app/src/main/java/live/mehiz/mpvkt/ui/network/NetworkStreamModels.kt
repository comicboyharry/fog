package live.mehiz.mpvkt.ui.network

import kotlinx.serialization.Serializable

@Serializable
data class SavedNetworkStream(
  val id: String,
  val title: String,
  val url: String,
  val protocol: StreamProtocol = StreamProtocol.Direct,
  val userAgent: String = "",
  val referer: String = "",
  val authorization: String = "",
)

@Serializable
enum class StreamProtocol(val label: String, val prefix: String) {
  Direct("HTTP / HLS", "https://"),
  RTSP("RTSP", "rtsp://"),
  RTMP("RTMP", "rtmp://"),
  WebDAV("WebDAV", "https://"),
  SMB("SMB", "smb://"),
}
