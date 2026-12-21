package nova;

public enum Module {
    FLY("Fly", "Movement"),
    PLAYER_ESP("PlayerESP", "Render"),
    BLOCK_ESP("BlockESP", "Render"),
    CHUNK_FINDER("ChunkFinder", "Intel"),
    STASH_FINDER("StashFinder", "Intel");

    public final String title, category;
    public boolean enabled;

    Module(String title, String category) {
        this.title = title;
        this.category = category;
    }
}
