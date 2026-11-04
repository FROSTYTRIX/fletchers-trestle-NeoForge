package net.frostytrix.fletcherstrestle.platform;

import java.util.ServiceLoader;

/** What each loader supplies to common code, found through META-INF/services in the loader's jar. */
public final class Services {
    public static final RegistrationPlatform REGISTRATION = load(RegistrationPlatform.class);
    public static final Platform PLATFORM = load(Platform.class);
    public static final NetworkPlatform NETWORK = load(NetworkPlatform.class);
    public static final AccessoriesPlatform ACCESSORIES = load(AccessoriesPlatform.class);
    public static final StoragePlatform STORAGE = load(StoragePlatform.class);

    private Services() {
    }

    private static <T> T load(Class<T> type) {
        return ServiceLoader.load(type).findFirst()
                .orElseThrow(() -> new IllegalStateException("No " + type.getName() + " for this loader"));
    }
}
