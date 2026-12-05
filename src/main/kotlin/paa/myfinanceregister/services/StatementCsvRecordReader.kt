package paa.myfinanceregister.services

internal object StatementCsvRecordReader {
    fun read(content: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val cells = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < content.length) {
            val character = content[index]
            when {
                character == '"' -> index = appendQuotedCharacter(content, index, field).also {
                    if (it == index) quoted = !quoted
                }
                character == ';' && !quoted -> addField(cells, field)
                (character == '\n' || character == '\r') && !quoted ->
                    addRecord(content, index, records, cells, field).also { index = it }
                else -> field.append(character)
            }
            index++
        }
        require(!quoted) { "CSV contains an unclosed quoted field" }
        addField(cells, field)
        if (cells.any(String::isNotBlank)) records.add(cells.toList())
        return records
    }

    private fun appendQuotedCharacter(content: String, index: Int, field: StringBuilder): Int {
        if (index + 1 < content.length && content[index + 1] == '"') {
            field.append('"')
            return index + 1
        }
        return index
    }

    private fun addRecord(
        content: String,
        index: Int,
        records: MutableList<List<String>>,
        cells: MutableList<String>,
        field: StringBuilder
    ): Int {
        addField(cells, field)
        if (cells.any(String::isNotBlank)) records.add(cells.toList())
        cells.clear()
        return if (content[index] == '\r' && content.getOrNull(index + 1) == '\n') index + 1 else index
    }

    private fun addField(cells: MutableList<String>, field: StringBuilder) {
        cells.add(field.toString().trim())
        field.clear()
    }
}
