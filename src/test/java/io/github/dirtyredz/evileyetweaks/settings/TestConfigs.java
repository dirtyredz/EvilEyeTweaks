package io.github.dirtyredz.evileyetweaks.settings;
import com.electronwill.nightconfig.core.CommentedConfig;
import net.neoforged.fml.config.IConfigSpec;
/** Test-only access to FML's sealed loaded-config fixture; production uses registered configs. */
public final class TestConfigs {
    private TestConfigs() {}
    public static IConfigSpec.ILoadedConfig loaded(CommentedConfig data) {
        try {
            var constructor=Class.forName("net.neoforged.fml.config.LoadedConfig").getDeclaredConstructor(
                CommentedConfig.class,java.nio.file.Path.class,net.neoforged.fml.config.ModConfig.class);
            constructor.setAccessible(true);
            return (IConfigSpec.ILoadedConfig)constructor.newInstance(data,null,null);
        } catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
}
