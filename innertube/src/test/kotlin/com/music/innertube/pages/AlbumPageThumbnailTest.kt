package com.music.innertube.pages

import com.music.innertube.models.response.BrowseResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumPageThumbnailTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun getThumbnail_prefersTwoColumnHeaderCoverOverLowResBackground() {
        val headerCover = "https://lh3.googleusercontent.com/cover=w544-h544-l90-rj"
        val payload = """
            {
              "context": {},
              "responseContext": {"visitorData": "test"},
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicResponsiveHeaderRenderer": {
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [
                                          {
                                            "url": "https://lh3.googleusercontent.com/cover=w120-h120-l90-rj",
                                            "width": 120,
                                            "height": 120
                                          },
                                          {
                                            "url": "$headerCover",
                                            "width": 544,
                                            "height": 544
                                          }
                                        ]
                                      }
                                    }
                                  },
                                  "buttons": [],
                                  "title": {"runs": [{"text": "Album"}]},
                                  "subtitle": {"runs": [{"text": "2026"}]}
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              },
              "background": {
                "musicThumbnailRenderer": {
                  "thumbnail": {
                    "thumbnails": [
                      {
                        "url": "https://lh3.googleusercontent.com/bg=w120-h120-l90-rj",
                        "width": 120,
                        "height": 120
                      }
                    ]
                  }
                }
              }
            }
        """.trimIndent()

        val response = json.decodeFromString<BrowseResponse>(payload)
        assertEquals(headerCover, AlbumPage.getThumbnail(response))
    }
}
