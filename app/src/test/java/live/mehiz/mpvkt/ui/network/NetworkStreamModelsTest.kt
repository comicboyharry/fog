package live.mehiz.mpvkt.ui.network

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkStreamModelsTest {

  @Test
  fun savedNetworkStreamRoundTripsWithFullFields() {
    val original = SavedNetworkStream(
      id = "stream-1",
      title = "Home NAS",
      url = "smb://192.168.1.10/media/movie.mkv",
      protocol = StreamProtocol.SMB,
      userAgent = "FOG/0.2.0",
      referer = "https://example.local",
      authorization = "Bearer token",
    )
    val encoded = Json.encodeToString(original)
    val decoded = Json.decodeFromString<SavedNetworkStream>(encoded)
    assertEquals(original, decoded)
  }

  @Test
  fun savedNetworkStreamUsesDefaultsForMissingOptionalFields() {
    val json = Json { ignoreUnknownKeys = true }
    val raw = """{"id":"s2","title":"Live","url":"https://example.com/live.m3u8","extra":true}"""
    val decoded = json.decodeFromString<SavedNetworkStream>(raw)

    assertEquals("s2", decoded.id)
    assertEquals("Live", decoded.title)
    assertEquals("https://example.com/live.m3u8", decoded.url)
    assertEquals(StreamProtocol.Direct, decoded.protocol)
    assertEquals("", decoded.userAgent)
    assertEquals("", decoded.referer)
    assertEquals("", decoded.authorization)
  }

  @Test
  fun streamProtocolPrefixesAndLabelsMatchExpectedSchemes() {
    assertEquals("https://", StreamProtocol.Direct.prefix)
    assertEquals("rtsp://", StreamProtocol.RTSP.prefix)
    assertEquals("rtmp://", StreamProtocol.RTMP.prefix)
    assertEquals("https://", StreamProtocol.WebDAV.prefix)
    assertEquals("smb://", StreamProtocol.SMB.prefix)
    assertEquals("HTTP / HLS", StreamProtocol.Direct.label)
  }
}
