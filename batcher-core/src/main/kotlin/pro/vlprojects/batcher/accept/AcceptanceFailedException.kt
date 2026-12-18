package pro.vlprojects.batcher.accept

public class AcceptanceFailedException(
    public val recordCount: Int,
) : RuntimeException("Records cannot be accepted, [records: $recordCount]")
