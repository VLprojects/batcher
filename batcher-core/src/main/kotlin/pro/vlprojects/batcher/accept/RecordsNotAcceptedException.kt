package pro.vlprojects.batcher.accept

public class RecordsNotAcceptedException(
    public val recordCount: Int,
) : RuntimeException("Records cannot be accepted, [records: $recordCount]")
