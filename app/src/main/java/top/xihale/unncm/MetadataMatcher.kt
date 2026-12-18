package top.xihale.unncm

import java.text.Normalizer

/**
 * 元数据匹配度门槛（#5）：网易云搜索返回的第一条结果必须和文件自身的信息对得上才允许应用，
 * 否则宁可不写，避免把别的歌的标题、歌手、歌词、封面安到这一首上。
 *
 * 有内嵌标签时以标签为准，没有时看文件名（不含扩展名）。标题和歌手两个条件都要满足：
 * - 标题：已有标题与结果标题足够像（编辑距离不超过较长一方的 20%）；没有标题时，结果标题必须出现在文件名里
 * - 歌手：已有歌手与结果歌手有交集；没有歌手时，至少一位结果歌手必须出现在文件名里
 *
 * 比较前会统一大小写并去掉空白、标点、重音符号，所以「晴天 - 周杰伦」「晴天－周杰伦」效果相同。
 */
object MetadataMatcher {

    /** 已知标题与结果标题的编辑距离上限（占较长一方的百分比），即相似度至少 0.8 */
    private const val MAX_TITLE_EDIT_PERCENT = 20

    /** 多位歌手在不同来源里的分隔写法 */
    private val ARTIST_SEPARATORS = charArrayOf('/', '、', ',', '，', ';', '；', '&')

    fun isConfidentMatch(fileName: String, known: MusicMetadata, candidate: MusicMetadata): Boolean {
        val fileNameKey = normalize(fileName)
        return titleAgrees(fileNameKey, known.title, candidate.title) &&
            artistsAgree(fileNameKey, known.artist, candidate.artist)
    }

    private fun titleAgrees(fileNameKey: String, knownTitle: String, candidateTitle: String): Boolean {
        val candidateKey = normalize(candidateTitle)
        if (candidateKey.isEmpty()) return false
        val knownKey = normalize(knownTitle)
        if (knownKey.isEmpty()) return fileNameKey.contains(candidateKey)

        val longer = maxOf(knownKey.length, candidateKey.length)
        return editDistance(knownKey, candidateKey) * 100 <= longer * MAX_TITLE_EDIT_PERCENT
    }

    private fun artistsAgree(fileNameKey: String, knownArtist: String, candidateArtist: String): Boolean {
        val candidateKeys = artistKeys(candidateArtist)
        if (candidateKeys.isEmpty()) return false
        val knownKeys = artistKeys(knownArtist)

        return if (knownKeys.isEmpty()) {
            candidateKeys.any { fileNameKey.contains(it) }
        } else {
            knownKeys.any { it in candidateKeys }
        }
    }

    private fun artistKeys(artist: String): Set<String> =
        artist.split(*ARTIST_SEPARATORS).map { normalize(it) }.filter { it.isNotEmpty() }.toSet()

    /** 只保留小写的字母和数字；重音字母先分解，去掉的重音符号自然被过滤 */
    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFKD)
        val builder = StringBuilder(decomposed.length)
        var index = 0
        while (index < decomposed.length) {
            val codePoint = decomposed.codePointAt(index)
            if (Character.isLetterOrDigit(codePoint)) {
                builder.appendCodePoint(Character.toLowerCase(codePoint))
            }
            index += Character.charCount(codePoint)
        }
        return builder.toString()
    }

    /** Levenshtein 编辑距离，按 UTF-16 码元逐位比较 */
    private fun editDistance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val substitution = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + substitution)
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }
}
