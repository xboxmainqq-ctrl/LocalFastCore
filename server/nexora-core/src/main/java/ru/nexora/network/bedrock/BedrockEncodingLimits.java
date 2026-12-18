package ru.nexora.network.bedrock;

/**
 * Context-specific limits for untrusted Bedrock protocol data.
 *
 * <p>The SERVER profile adapts the server-side limit-profile approach used by
 * PowerNukkitX Protocol's EncodingSettings (Apache-2.0), while keeping NEXORA's
 * transport-specific batch and token limits independent.</p>
 *
 * @see <a href="https://github.com/PowerNukkitX/Protocol/blob/main/bedrock-codec/src/main/java/org/cloudburstmc/protocol/bedrock/data/EncodingSettings.java">PowerNukkitX EncodingSettings</a>
 */
public record BedrockEncodingLimits(
        int maxListSize,
        int maxByteArrayBytes,
        int maxNetworkNbtBytes,
        int maxItemNbtBytes,
        int maxStringBytes,
        int maxInventoryActions,
        int maxPlayerBlockActions,
        int maxSkinImageWidth,
        int maxSkinImageHeight,
        int maxSkinImageBytes,
        int maxCraftResults
) {
    public static final BedrockEncodingLimits SERVER = new BedrockEncodingLimits(
            1_024,
            512 * 1_024,
            512 * 1_024,
            100 * 1_024,
            32 * 1_024,
            100,
            100,
            4_096,
            4_096,
            64 * 1_024 * 1_024,
            16
    );

    public BedrockEncodingLimits {
        if (maxListSize < 1 || maxByteArrayBytes < 1 || maxNetworkNbtBytes < 1
                || maxItemNbtBytes < 1 || maxStringBytes < 1 || maxInventoryActions < 1
                || maxPlayerBlockActions < 1 || maxSkinImageWidth < 1
                || maxSkinImageHeight < 1 || maxSkinImageBytes < 1 || maxCraftResults < 1) {
            throw new IllegalArgumentException("Bedrock encoding limits must all be positive");
        }
    }
}
