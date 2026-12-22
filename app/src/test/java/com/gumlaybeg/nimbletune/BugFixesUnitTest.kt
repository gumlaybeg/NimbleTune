package com.gumlaybeg.nimbletune

import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.models.MultiQueueObject
import com.gumlaybeg.nimbletune.playback.CrossfadeCurve
import com.gumlaybeg.nimbletune.recognition.ShazamSignatureGenerator
import com.gumlaybeg.nimbletune.ui.utils.resize
import com.gumlaybeg.nimbletune.utils.AppleMusicTrendingService
import com.gumlaybeg.nimbletune.utils.Mp4MetadataEmbedder
import com.gumlaybeg.nimbletune.utils.SongDetailsFetcher
import com.gumlaybeg.nimbletune.utils.YTPlayerUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.sin

class BugFixesUnitTest {

    @Test
    fun shazamSignature_usesValidHeaderCrcAndBandMarkers() {
        val sampleRate = ShazamSignatureGenerator.SAMPLE_RATE
        val durationSeconds = 6
        val samples = ShortArray(sampleRate * durationSeconds) { i ->
            val t = i.toDouble() / sampleRate
            // Multi-tone chord spanning all four Shazam bands (250-5500 Hz) with time modulation
            // so local 2D spectrogram peaks trigger across bands.
            val env = 0.5 + 0.5 * sin(2.0 * PI * 1.5 * t)
            val signal = (
                sin(2.0 * PI * 380.0 * t) +
                    sin(2.0 * PI * 920.0 * t) +
                    sin(2.0 * PI * 2100.0 * t) +
                    sin(2.0 * PI * 4200.0 * t)
                ) * env * 120.0 // Also exercises room-level gain normalization
            signal.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val sig = ShazamSignatureGenerator.generateSignatureBytes(samples)
        assertNotNull("Expected non-null Shazam signature", sig)
        val bytes = sig!!
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(0xCAFE2580.toInt(), buf.getInt(0))
        val crc = CRC32().apply { update(bytes, 8, bytes.size - 8) }
        assertEquals(crc.value.toInt(), buf.getInt(4))

        val bodyLen = buf.getInt(8)
        assertEquals(bytes.size - 48, bodyLen)
        assertEquals(0x94119C00.toInt(), buf.getInt(12))
        assertEquals(3 shl 27, buf.getInt(28))
        assertEquals(samples.size + sampleRate * 24 / 100, buf.getInt(40))
        assertEquals((15 shl 19) + 0x40000, buf.getInt(44))
        assertEquals(0x40000000, buf.getInt(48))
        assertEquals(bodyLen, buf.getInt(52))

        // Walk band headers and ensure markers are in 0x60030040..0x60030043
        var offset = 56
        val markers = mutableListOf<Int>()
        while (offset < bytes.size) {
            val marker = buf.getInt(offset)
            val bandLen = buf.getInt(offset + 4)
            markers += marker
            assertTrue("Unexpected band marker 0x${marker.toString(16)}", marker in 0x60030040..0x60030043)
            val padded = bandLen + (4 - (bandLen % 4)) % 4
            offset += 8 + padded
        }
        assertEquals(bytes.size, offset)
        assertTrue("Expected at least one frequency band in signature", markers.isNotEmpty())

        val uri = ShazamSignatureGenerator.generateSignatureUri(samples)
        assertNotNull(uri)
        assertTrue(uri!!.startsWith("data:audio/vnd.shazam.sig;base64,"))
    }

    @Test
    fun resize_upgradesGoogleUserContentYtimgAndMzstaticUrls() {
        val lowGoogle = "https://lh3.googleusercontent.com/abc123=w120-h120-l90-rj"
        assertEquals(
            "https://lh3.googleusercontent.com/abc123=w1080-h1080-p-l90-rj",
            lowGoogle.resize(1080, 1080),
        )

        val sGoogle = "https://yt3.ggpht.com/artist123=s60-c-k-c0x00ffffff-no-rj"
        assertEquals(
            "https://yt3.ggpht.com/artist123=s544-c-k-c0x00ffffff-no-rj",
            sGoogle.resize(544, 544),
        )

        val ytimg = "https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg?sqp=1"
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg?sqp=1",
            ytimg.resize(544, 544),
        )

        val mzstatic = "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/aa/bb/cc/cover.jpg/170x170bb.png"
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music116/v4/aa/bb/cc/cover.jpg/600x600bb.png",
            mzstatic.resize(600, 600),
        )
    }

    @Test
    fun appleTrending_parsesItunesRssFallbackAndBuildsCharts() {
        val itunesSongsJson = """
            {
              "feed": {
                "updated": {"label": "2026-12-11T09:00:00-07:00"},
                "entry": [
                  {
                    "im:name": {"label": "American Pie"},
                    "im:image": [
                      {"label": "https://is1-ssl.mzstatic.com/image/thumb/Music/cover.jpg/55x55bb.png"},
                      {"label": "https://is1-ssl.mzstatic.com/image/thumb/Music/cover.jpg/170x170bb.png"}
                    ],
                    "id": {"label": "https://music.apple.com/us/album/id1", "attributes": {"im:id": "1440834619"}},
                    "im:artist": {"label": "Don McLean", "attributes": {"href": "https://music.apple.com/us/artist/don-mclean/733872?uo=2"}},
                    "category": {"attributes": {"im:id": "21", "label": "Rock"}},
                    "im:releaseDate": {"label": "1971-10-24T05:00:00-07:00"},
                    "link": [
                      {"attributes": {"rel": "alternate", "href": "https://music.apple.com/us/album/american-pie/1440834532"}}
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val itunesAlbumsJson = """
            {
              "feed": {
                "entry": {
                  "im:name": {"label": "American Pie (Album)"},
                  "im:image": [{"label": "https://is1-ssl.mzstatic.com/image/thumb/Music/cover.jpg/170x170bb.png"}],
                  "id": {"attributes": {"im:id": "1440834532"}},
                  "im:artist": {"label": "Don McLean", "attributes": {"href": "https://music.apple.com/us/artist/don-mclean/733872?uo=2"}},
                  "link": {"attributes": {"rel": "alternate", "href": "https://music.apple.com/us/album/american-pie/1440834532"}}
                }
              }
            }
        """.trimIndent()

        val songsFeed = AppleMusicTrendingService.parseItunesRssFeed(itunesSongsJson)
        val albumsFeed = AppleMusicTrendingService.parseItunesRssFeed(itunesAlbumsJson)
        val data = AppleMusicTrendingService.buildTrendingData("us", songsFeed, albumsFeed)

        assertEquals(1, data.songs.size)
        assertEquals("American Pie", data.songs[0].title)
        assertEquals("Don McLean", data.songs[0].artistName)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/Music/cover.jpg/600x600bb.png",
            data.songs[0].artworkUrl,
        )
        assertEquals(1, data.artists.size)
        assertEquals("Don McLean", data.artists[0].name)
        assertEquals(2, data.artists[0].chartCount)
    }

    @Test
    fun queueSnapshotAndBounds_preventOutOfBoundsMutations() {
        val songs = (0 until 20).map { idx ->
            MediaMetadata(
                id = "dQw4w9WgX%02d".format(idx).take(11),
                title = "Track $idx",
                artists = listOf(MediaMetadata.Artist(id = null, name = "Artist")),
                duration = 180,
                genre = null,
                shuffleIndex = idx,
            )
        }
        val mq = MultiQueueObject(
            id = 1L,
            title = "Test Queue",
            queue = ArrayList(songs),
            shuffled = true,
            queuePos = 17,
            index = 0,
        )

        val snapshot = mq.deepCopy()
        // Mutating the live queue down to 1 element must not affect the captured snapshot.
        mq.replaceAll(listOf(songs.first()))

        assertEquals(20, snapshot.queue.size)
        assertEquals(1, mq.queue.size)
        assertEquals(0, mq.getQueuePosShuffled())
        mq.setCurrentQueuePos(17)
        assertEquals(0, mq.queuePos)
    }

    @Test
    fun ytPlayerUtils_validatesYouTubeVideoIds() {
        assertTrue(YTPlayerUtils.isLikelyYouTubeVideoId("dQw4w9WgXcQ"))
        assertTrue(YTPlayerUtils.isLikelyYouTubeVideoId("aSebQtGamrg"))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId("103783"))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId("120760"))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId("ytp_abc12345"))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId("LA123456"))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId(""))
        assertFalse(YTPlayerUtils.isLikelyYouTubeVideoId(null))
    }

    @Test
    fun crossfadeCurve_preservesConstantPowerAndEndpoints() {
        for (curve in CrossfadeCurve.entries) {
            assertEquals(1f, curve.fadeOut(0f), 1e-4f)
            assertEquals(0f, curve.fadeIn(0f), 1e-4f)
            assertEquals(0f, curve.fadeOut(1f), 1e-4f)
            assertEquals(1f, curve.fadeIn(1f), 1e-4f)

            var prevOut = curve.fadeOut(0f)
            var prevIn = curve.fadeIn(0f)
            for (step in 0..20) {
                val t = step / 20f
                val outGain = curve.fadeOut(t)
                val inGain = curve.fadeIn(t)
                val power = outGain * outGain + inGain * inGain
                assertEquals("Power mismatch for $curve at t=$t", 1f, power, 1e-4f)
                assertTrue("fadeOut not monotonic for $curve at t=$t", outGain <= prevOut + 1e-5f)
                assertTrue("fadeIn not monotonic for $curve at t=$t", inGain >= prevIn - 1e-5f)
                prevOut = outGain
                prevIn = inGain
            }
            assertEquals(1f, curve.fadeOut(-0.5f), 1e-4f)
            assertEquals(0f, curve.fadeIn(-0.5f), 1e-4f)
            assertEquals(0f, curve.fadeOut(1.5f), 1e-4f)
            assertEquals(1f, curve.fadeIn(1.5f), 1e-4f)
        }
        assertEquals(CrossfadeCurve.SMOOTHSTEP, CrossfadeCurve.fromName("smoothstep"))
        assertEquals(CrossfadeCurve.EQUAL_POWER, CrossfadeCurve.fromName("unknown"))
    }

    @Test
    fun songDetailsFetcher_infersReleaseTypeAndParsesCredits() {
        assertEquals("Single", SongDetailsFetcher.inferReleaseType("Track - Single", 1))
        assertEquals("EP", SongDetailsFetcher.inferReleaseType("Mini Collection - EP", 4))
        assertEquals("Album", SongDetailsFetcher.inferReleaseType("Dangerous", 14))
        assertEquals("Single", SongDetailsFetcher.inferReleaseType("Standalone", 1))

        val desc = """
            Provided to YouTube by Epic Records
            Remember the Time · Michael Jackson
            Dangerous
            ℗ 1991 MJJ Productions Inc.
            Released on: 1991-11-26
            Composer: Michael Jackson, Teddy Riley
            Lyricist: Bernard Belle
            Producer: Teddy Riley
            Auto-generated by YouTube.
        """.trimIndent()

        val credits = SongDetailsFetcher.parseYouTubeCredits(desc)
        assertEquals("Epic Records", credits.label)
        assertEquals("Dangerous", credits.albumName)
        assertEquals("℗ 1991 MJJ Productions Inc.", credits.copyright)
        assertTrue(credits.composers.contains("Michael Jackson, Teddy Riley"))
        assertTrue(credits.lyricists.contains("Bernard Belle"))
        assertTrue(credits.producers.contains("Teddy Riley"))
    }

    @Test
    fun mp4MetadataEmbedder_writesAtomsAndShiftsStcoOffsets() {
        fun box(type: String, payload: ByteArray): ByteArray {
            val out = ByteBuffer.allocate(8 + payload.size).order(ByteOrder.BIG_ENDIAN)
            out.putInt(8 + payload.size)
            out.put(type.toByteArray(Charsets.ISO_8859_1))
            out.put(payload)
            return out.array()
        }

        val ftyp = box("ftyp", "M4A \u0000\u0000\u0000\u0000M4A mp42".toByteArray(Charsets.ISO_8859_1))
        val mdatPayload = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val mdat = box("mdat", mdatPayload)

        val stcoPlaceholder = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(0) // version + flags
            putInt(1) // entry_count
            putInt(0) // placeholder chunk offset
        }.array()
        val moovPrototype = box("moov", box("trak", box("mdia", box("minf", box("stbl", box("stco", stcoPlaceholder))))))
        val originalMdatPayloadOffset = ftyp.size + moovPrototype.size + 8

        val stcoReal = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(0)
            putInt(1)
            putInt(originalMdatPayloadOffset)
        }.array()
        val moov = box("moov", box("trak", box("mdia", box("minf", box("stbl", box("stco", stcoReal))))))

        val tempFile = File.createTempFile("mp4_embed_test_", ".m4a")
        val nonMp4File = File.createTempFile("mp4_embed_bad_", ".bin")
        try {
            ByteArrayOutputStream().apply {
                write(ftyp)
                write(moov)
                write(mdat)
            }.toByteArray().also { tempFile.writeBytes(it) }

            val fakeJpeg = byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
                0x00, 0x10, 'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(),
            )

            val ok = Mp4MetadataEmbedder.embed(
                tempFile,
                Mp4MetadataEmbedder.TagData(
                    title = "Remember the Time",
                    artist = "Michael Jackson",
                    albumArtist = "Michael Jackson",
                    album = "Dangerous",
                    date = "1991",
                    genre = "Pop",
                    coverArt = fakeJpeg,
                    coverMimeType = "image/jpeg",
                ),
            )
            assertTrue("Expected Mp4MetadataEmbedder.embed to succeed", ok)

            val updated = tempFile.readBytes()
            val updatedAsLatin1 = String(updated, Charsets.ISO_8859_1)
            assertTrue(updatedAsLatin1.contains("Remember the Time"))
            assertTrue(updatedAsLatin1.contains("Michael Jackson"))
            assertTrue(updatedAsLatin1.contains("Dangerous"))
            assertTrue(updatedAsLatin1.contains("covr"))

            val buf = ByteBuffer.wrap(updated).order(ByteOrder.BIG_ENDIAN)
            val newMoovSize = buf.getInt(ftyp.size)
            val expectedMdatPayloadOffset = ftyp.size + newMoovSize + 8
            val stcoIndex = updatedAsLatin1.indexOf("stco")
            assertTrue(stcoIndex > 0)
            val patchedChunkOffset = buf.getInt(stcoIndex + 12)
            assertEquals(expectedMdatPayloadOffset, patchedChunkOffset)

            nonMp4File.writeBytes("not an mp4 file".toByteArray())
            assertFalse(Mp4MetadataEmbedder.embed(nonMp4File, Mp4MetadataEmbedder.TagData(title = "Test")))
        } finally {
            tempFile.delete()
            nonMp4File.delete()
        }
    }
}
