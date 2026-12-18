package pro.vlprojects.batcher.buffer.usage

public interface RecordCountUsage : BufferUsage {
    public fun countRecords(): Int
}
