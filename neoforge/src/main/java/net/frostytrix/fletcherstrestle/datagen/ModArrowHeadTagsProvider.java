package net.frostytrix.fletcherstrestle.datagen;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.material.ArrowHeadDef;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.material.builtin.BuiltinArrowHeads;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/** Tags on the arrow head registry. */
public class ModArrowHeadTagsProvider extends TagsProvider<ArrowHeadDef> {

    public ModArrowHeadTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, ExistingFileHelper existingFileHelper) {
        super(output, ModMaterialRegistries.ARROW_HEAD, lookupProvider, FletcherTrestle.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Made from a barrier: creative only, so the Fletcher never sells it.
        this.tag(ModTags.Materials.neverRandom(ModMaterialRegistries.ARROW_HEAD))
                .add(BuiltinArrowHeads.BLACK_HOLE);
    }
}
