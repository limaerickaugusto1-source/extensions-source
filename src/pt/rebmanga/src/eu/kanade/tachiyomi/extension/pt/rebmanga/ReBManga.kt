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

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? = null

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate = SMangaUpdate(
        manga = { manga },
        chapters = { chapters },
    )

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        emptyList()
}
