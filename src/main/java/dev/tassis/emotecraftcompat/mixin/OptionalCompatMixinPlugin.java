package dev.tassis.emotecraftcompat.mixin;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public final class OptionalCompatMixinPlugin implements IMixinConfigPlugin {
    private static final String EMF_MOD_ID = "entity_model_features";
    private static final String EMOTECRAFT_MOD_ID = "emotecraft";
    private static final String PLAYER_ANIMATOR_MOD_ID = "playeranimator";
    private static final String BENDYLIB_MOD_ID = "bendylib";
    private static final String AFFECTED_EMOTECRAFT_VERSION = "2.4.12";
    private static final String HUMANOID_MODEL_DESCRIPTOR =
            "(Lnet/minecraft/client/model/HumanoidModel;)V";
    private static final String BEND_COPY_RESET_DESCRIPTOR =
            "(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/client/model/HumanoidModel;)V";
    private static final String BEND_COMPAT_OWNER =
            "dev/tassis/emotecraftcompat/compat/PlayerAnimatorBendCompat";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return shouldApplyMixin(
                mixinClassName,
                OptionalCompatMixinPlugin::isModLoaded,
                OptionalCompatMixinPlugin::getModVersion
        );
    }

    public static boolean shouldApplyMixin(String mixinClassName, Predicate<String> isLoaded) {
        return shouldApplyMixin(mixinClassName, isLoaded, ignored -> AFFECTED_EMOTECRAFT_VERSION);
    }

    public static boolean shouldApplyMixin(
            String mixinClassName,
            Predicate<String> isLoaded,
            Function<String, String> versionLookup
    ) {
        if (mixinClassName.endsWith("EmotecraftConfigurationSyncMixin")) {
            return isLoaded.test(EMOTECRAFT_MOD_ID)
                    && isAffectedEmotecraftVersion(versionLookup.apply(EMOTECRAFT_MOD_ID));
        }
        if (mixinClassName.endsWith("EMFAnimationEntityContextMixin")) {
            return isLoaded.test(EMF_MOD_ID);
        }
        if (mixinClassName.endsWith("HumanoidModelBendCopyMixin")
                || mixinClassName.endsWith("PlayerModelLayerBendMixin")
                || mixinClassName.endsWith("PlayerAnimatorAnimationApplierMixin")
                || mixinClassName.endsWith("PlayerAnimatorBendHelperMixin")) {
            return isLoaded.test(PLAYER_ANIMATOR_MOD_ID) && isLoaded.test(BENDYLIB_MOD_ID);
        }
        return true;
    }

    static boolean isAffectedEmotecraftVersion(String version) {
        return version != null && (version.equals(AFFECTED_EMOTECRAFT_VERSION)
                || version.startsWith(AFFECTED_EMOTECRAFT_VERSION + "+")
                || version.startsWith(AFFECTED_EMOTECRAFT_VERSION + "-"));
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith("HumanoidModelBendCopyMixin")) {
            injectHumanoidModelBendCopyReset(targetClass);
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    static int injectHumanoidModelBendCopyReset(ClassNode targetClass) {
        int matchedMethods = 0;
        int patchedReturns = 0;
        for (var method : targetClass.methods) {
            if (!HUMANOID_MODEL_DESCRIPTOR.equals(method.desc)) {
                continue;
            }
            matchedMethods++;
            for (AbstractInsnNode instruction = method.instructions.getFirst();
                 instruction != null;
                 instruction = instruction.getNext()) {
                if (instruction.getOpcode() != Opcodes.RETURN) {
                    continue;
                }
                InsnList reset = new InsnList();
                reset.add(new VarInsnNode(Opcodes.ALOAD, 0));
                reset.add(new VarInsnNode(Opcodes.ALOAD, 1));
                reset.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        BEND_COMPAT_OWNER,
                        "resetUncopiedBends",
                        BEND_COPY_RESET_DESCRIPTOR,
                        false
                ));
                method.instructions.insertBefore(instruction, reset);
                patchedReturns++;
            }
        }
        if (matchedMethods != 1 || patchedReturns == 0) {
            throw new IllegalStateException(
                    "Expected one HumanoidModel copy method, found " + matchedMethods
                            + " methods and " + patchedReturns + " returns"
            );
        }
        return patchedReturns;
    }

    private static boolean isModLoaded(String modId) {
        return FMLLoader.getLoadingModList().getModFileById(modId) != null;
    }

    private static String getModVersion(String modId) {
        var modFile = FMLLoader.getLoadingModList().getModFileById(modId);
        if (modFile == null) {
            return null;
        }
        return modFile.getMods().stream()
                .filter(mod -> modId.equals(mod.getModId()))
                .map(mod -> mod.getVersion().toString())
                .findFirst()
                .orElse(null);
    }
}
