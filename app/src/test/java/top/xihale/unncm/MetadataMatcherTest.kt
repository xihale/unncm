package top.xihale.unncm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataMatcherTest {

    /** 没有任何内嵌标签：只能靠文件名判断 */
    private val unknown = MusicMetadata("", "", "")

    private fun meta(title: String, artist: String) = MusicMetadata(title, artist, "")

    // --- 匹配度足够，应该应用 ---

    @Test
    fun `embedded tags equal to the search result match even when the file name is unrelated`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "01",
                known = meta("晴天", "周杰伦"),
                candidate = meta("晴天", "周杰伦")
            )
        )
    }

    @Test
    fun `netease default file name matches when nothing is embedded`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "晴天 - 周杰伦",
                known = unknown,
                candidate = meta("晴天", "周杰伦")
            )
        )
    }

    @Test
    fun `case, punctuation and full-width characters do not break the match`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "Mr. Blue Sky（Live）－Electric Light Orchestra",
                known = unknown,
                candidate = meta("MR BLUE SKY", "Electric Light Orchestra")
            )
        )
    }

    @Test
    fun `accented letters match their plain form`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "Beyonce - Halo",
                known = unknown,
                candidate = meta("Halo", "Beyoncé")
            )
        )
    }

    @Test
    fun `tag title differing from the result only by case or punctuation matches`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "07",
                known = meta("BOHEMIAN RHAPSODY", "Queen"),
                candidate = meta("Bohemian Rhapsody", "Queen")
            )
        )
    }

    @Test
    fun `any shared artist is enough when several are credited`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "11",
                known = meta("合唱", "甲、乙"),
                candidate = meta("合唱", "甲/丙")
            )
        )
    }

    @Test
    fun `one differing character in a five character title still matches`() {
        assertTrue(
            MetadataMatcher.isConfidentMatch(
                fileName = "12",
                known = meta("说好的幸福呢", "周杰伦"),
                candidate = meta("说好的幸福吗", "周杰伦")
            )
        )
    }

    // --- 匹配度不足，不应该应用 ---

    @Test
    fun `unrelated top hit is rejected when nothing is known about the file`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "01",
                known = unknown,
                candidate = meta("晴天", "周杰伦")
            )
        )
    }

    @Test
    fun `another song by the same artist is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "夜曲 - 周杰伦",
                known = meta("夜曲", "周杰伦"),
                candidate = meta("晴天", "周杰伦")
            )
        )
    }

    @Test
    fun `the same title by another artist is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "合唱",
                known = meta("合唱", "甲"),
                candidate = meta("合唱", "乙")
            )
        )
    }

    @Test
    fun `another version of the same song is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "13",
                known = meta("晴天 (Live)", "周杰伦"),
                candidate = meta("晴天", "周杰伦")
            )
        )
    }

    @Test
    fun `one differing character in a four character title is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "14",
                known = meta("告白气球", "周杰伦"),
                candidate = meta("告别气球", "周杰伦")
            )
        )
    }

    @Test
    fun `result title missing from the file name is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "晴天 - 周杰伦",
                known = unknown,
                candidate = meta("夜曲", "周杰伦")
            )
        )
    }

    @Test
    fun `a title-only file name gives no artist evidence and is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "合唱",
                known = unknown,
                candidate = meta("合唱", "甲")
            )
        )
    }

    @Test
    fun `another artist in the file name than in the result is rejected`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "合唱 - 乙",
                known = unknown,
                candidate = meta("合唱", "甲")
            )
        )
    }

    @Test
    fun `a punctuation-only result title is rejected even when the artist matches`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "周杰伦",
                known = unknown,
                candidate = meta("？！", "周杰伦")
            )
        )
    }

    @Test
    fun `a punctuation-only result artist is rejected even when the title matches`() {
        assertFalse(
            MetadataMatcher.isConfidentMatch(
                fileName = "晴天",
                known = unknown,
                candidate = meta("晴天", "？！")
            )
        )
    }
}
