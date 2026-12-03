package com.zerodonghua.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Public AniList metadata client. It deliberately fetches metadata only, never video streams. */
object AniListRepository {
    private const val ENDPOINT = "https://graphql.anilist.co"

    fun fetchCatalog(): List<Donghua> {
        return listOf("CN", "JP").flatMap { country ->
            runCatching { fetchCountry(country) }.getOrDefault(emptyList())
        }.distinctBy { it.id }.sortedByDescending { it.score ?: 0 }
    }

    private fun fetchCountry(country: String): List<Donghua> {
        val query = """
            query {
              Page(page: 1, perPage: 25) {
                media(type: ANIME, countryOfOrigin: "$country", sort: POPULARITY_DESC) {
                  id
                  title { romaji english }
                  coverImage { extraLarge large }
                  description(asHtml: false)
                  genres
                  episodes
                  averageScore
                  countryOfOrigin
                }
              }
            }
        """.trimIndent()

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZeroDonghua/0.3 Android")
        }

        return try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(JSONObject().put("query", query).toString())
            }
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (responseCode !in 200..299) error("AniList HTTP $responseCode")

            val media = JSONObject(body).getJSONObject("data")
                .getJSONObject("Page").getJSONArray("media")
            buildList {
                for (index in 0 until media.length()) {
                    val item = media.getJSONObject(index)
                    val titleObject = item.optJSONObject("title") ?: JSONObject()
                    val cover = item.optJSONObject("coverImage") ?: JSONObject()
                    val genresArray = item.optJSONArray("genres")
                    val genres = buildList {
                        if (genresArray != null) {
                            for (genreIndex in 0 until genresArray.length()) add(genresArray.optString(genreIndex))
                        }
                    }.take(2).joinToString(" · ").ifBlank { "Anime · Fantasy" }
                    val episodeCount = item.optInt("episodes", 0)
                    val countryCode = item.optString("countryOfOrigin", country)
                    add(
                        Donghua(
                            title = titleObject.optString("english").takeIf { it.isNotBlank() }
                                ?: titleObject.optString("romaji", "Tanpa judul"),
                            genre = genres,
                            episode = if (episodeCount > 0) "$episodeCount episode" else "Episode belum diketahui",
                            description = item.optString("description", "Deskripsi belum tersedia."),
                            id = item.optInt("id"),
                            coverImage = cover.optString("extraLarge").takeIf { it.isNotBlank() }
                                ?: cover.optString("large").takeIf { it.isNotBlank() },
                            country = countryCode,
                            score = item.optInt("averageScore").takeIf { it > 0 }
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
