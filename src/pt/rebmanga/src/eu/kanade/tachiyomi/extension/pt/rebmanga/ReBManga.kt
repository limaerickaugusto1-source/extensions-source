// ReBManga extension build test
package eu.kanade.tachiyomi.extension.pt.rebmanga

import eu.kanade.tachiyomi.source.model.FilterList
import keiyoushi.annotation.Source
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.network.post
import keiyoushi.source.KeiSource
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.source.model.SMangaUpdate
import keiyoushi.utils.asJsoup
import keiyoushi.utils.parseAs
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.Jsoup

@Source
abstract class ReBManga : KeiSource() {

    override suspend fun getPopularMangaList(page: Int): MangasPage =
        MangasPage(emptyList(), false)

    override suspend fun getLatestMangaList(page: Int): MangasPage =
        MangasPage(emptyList(), false)

    override suspend fun getSearchMangaList(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage = MangasPage(emptyList(), false)

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host) return null
        if (!url.encodedPath.contains("/pt/manga/")) return null

        val document = client.get(url, Fetch.DOCUMENT).asJsoup()
        val title = document.selectFirst("h1")?.text() ?: return null

        return SManga.create().apply {
            this.url = url.encodedPath
            this.title = title
        }
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        if (!fetchChapters) return SMangaUpdate(manga, chapters)

        val document = client.get(
            "$baseUrl${manga.url}",
            Fetch.DOCUMENT,
        ).asJsoup()

        fun parseChapters(doc: org.jsoup.nodes.Document): List<SChapter> =
            doc.select(".chapters-list article.chapter-item").mapNotNull { element ->
                val link = element.selectFirst("a.chapter-link")
                    ?: return@mapNotNull null

                SChapter.create().apply {
                    url = link.absUrl("href").removePrefix(baseUrl)
                    name = element.selectFirst("h3.chapter-title")?.text()
                        ?: link.text()
                }
            }

        val chapterList = parseChapters(document).toMutableList()
        val knownUrls = chapterList.map { it.url }.toMutableSet()

        val categoryId = document.selectFirst(".chapters-list")
            ?.attr("data-category")
            ?.takeIf { it.isNotBlank() }
            ?: return SMangaUpdate(manga, chapterList)

        val nonce = Regex("\"nonce\"\\s*:\\s*\"([^\"]+)\"")
            .find(document.html())
            ?.groupValues?.get(1)
            ?: return SMangaUpdate(manga, chapterList)

        val ajaxUrl = Regex("\"ajax_url\"\\s*:\\s*\"([^\"]+)\"")
            .find(document.html())
            ?.groupValues?.get(1)
            ?: "$baseUrl/wp-admin/admin-ajax.php"

        val language = Regex("\"current_lang\"\\s*:\\s*\"([^\"]+)\"")
            .find(document.html())
            ?.groupValues?.get(1)
            ?: "pt"

        val order = document.selectFirst(".series-chapter-order .active")
            ?.attr("data-sort")
            ?: "desc"

        var page = 2
        var hasMore = true

        while (hasMore) {
            val body = FormBody.Builder()
                .add("action", "mangaverse_load_more")
                .add("nonce", nonce)
                .add("page", page.toString())
                .add("type", "series")
                .add("category_id", categoryId)
                .add("order", order)
                .add("lang", language)
                .build()

            val response = client.post(
                ajaxUrl,
                Fetch.XHR,
                body,
            ).parseAs<AjaxResponse>()

            if (!response.success) break

            val newChapters = parseChapters(
                Jsoup.parse(response.data.html),
            ).filter { knownUrls.add(it.url) }

            if (newChapters.isEmpty()) break

            chapterList += newChapters
            hasMore = response.data.hasMore
            page++
        }

        return SMangaUpdate(manga, chapterList)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> {
        val document = client.get(
            "$baseUrl${chapter.url}",
            Fetch.DOCUMENT,
        ).asJsoup()

        return document.select(
            ".entry-content figure.wp-block-image img[data-src]",
        ).mapIndexed { index, image ->
            Page(index, imageUrl = image.absUrl("data-src"))
        }
    }
}

@Serializable
private class AjaxResponse(
    val success: Boolean,
    val data: AjaxData,
)

@Serializable
private class AjaxData(
    val html: String,
    @SerialName("has_more")
    val hasMore: Boolean,
)
