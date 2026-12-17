package pro.vlprojects.batcher.accept.usage

public interface RecordCountUsage : BufferUsage {
    public fun countRecords(): Int
}
