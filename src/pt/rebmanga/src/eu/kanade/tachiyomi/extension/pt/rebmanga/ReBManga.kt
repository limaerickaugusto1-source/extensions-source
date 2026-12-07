package eu.kanade.tachiyomi.extension.pt.rebmanga

import eu.kanade.tachiyomi.source.model.FilterList
import keiyoushi.annotation.Source
import keiyoushi.source.KeiSource
import keiyoushi.source.model.MangasPage
import keiyoushi.source.model.Page
import keiyoushi.source.model.SChapter
import keiyoushi.source.model.SManga
import keiyoushi.source.model.SMangaUpdate
import okhttp3.HttpUrl
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.utils.asJsoup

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
    ): SMangaUpdate = SMangaUpdate(
        manga = { manga },
        chapters = { chapters },
    )

    override suspend fun getPageList(chapter: SChapter): List<Page> {
    val document = client.get(chapter.url, Fetch.DOCUMENT).asJsoup()
    return document.select(".entry-content figure.wp-block-image img[data-src]")
        .mapIndexed { index, image ->
            Page(index, imageUrl = image.absUrl("data-src"))
        }
    }
