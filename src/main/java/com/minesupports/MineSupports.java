package com.minesupports;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.world.item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Mod(MineSupports.ID)
public class MineSupports {
    public static final String ID = "minesupports";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SupportRecipe>> SUPPORT_RECIPE =
            SERIALIZERS.register("support", () -> new SimpleCraftingRecipeSerializer<>(SupportRecipe::new));

    public static final List<DeferredItem<BlockItem>> SUPPORTS = new ArrayList<>();

    static {
        for (WoodType wood : WoodType.values()) {
            DeferredBlock<SupportBlock> block = BLOCKS.register(wood.id + "_support",
                    () -> new SupportBlock(BlockBehaviour.Properties.ofFullCopy(wood.planks).noOcclusion(), wood.flammable));
            SUPPORTS.add(ITEMS.registerSimpleBlockItem(block));
        }
    }

    private static final List<DeferredItem<BlockItem>> EXTRAS = new ArrayList<>();
    private static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    private static void block(String name, Supplier<Block> factory) {
        EXTRAS.add(ITEMS.registerSimpleBlockItem(BLOCKS.register(name, factory)));
    }

    private static final List<DeferredItem<? extends Item>> TOOLS = new ArrayList<>();

    private static void marker(String color) {
        DeferredBlock<MarkBlock> mark = BLOCKS.register(color + "_mark",
                () -> new MarkBlock(BlockBehaviour.Properties.of().noCollission().instabreak().noOcclusion().replaceable()));
        TOOLS.add(ITEMS.register(color + "_marker", () -> new MarkerItem(new Item.Properties().durability(64), mark)));
    }

    static {
        BLOCKS.register("ceiling_crack", () -> new CeilingCrackBlock(BlockBehaviour.Properties.of()
                .noCollission().noOcclusion().replaceable().instabreak().noLootTable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
        block("oak_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion().noCollission()));
        block("oak_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("spruce_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion().noCollission()));
        block("spruce_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("birch_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_PLANKS).noOcclusion().noCollission()));
        block("birch_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("jungle_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS).noOcclusion().noCollission()));
        block("jungle_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("acacia_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_PLANKS).noOcclusion().noCollission()));
        block("acacia_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ACACIA_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("dark_oak_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion().noCollission()));
        block("dark_oak_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("mangrove_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MANGROVE_PLANKS).noOcclusion().noCollission()));
        block("mangrove_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.MANGROVE_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("cherry_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_PLANKS).noOcclusion().noCollission()));
        block("cherry_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("crimson_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_PLANKS).noOcclusion().noCollission()));
        block("crimson_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("warped_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WARPED_PLANKS).noOcclusion().noCollission()));
        block("warped_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WARPED_PLANKS).noOcclusion(), FacingBlock.Kind.PANEL));
        block("steel_lining", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), FacingBlock.Kind.PANEL));
        block("steel_brace", () -> new BraceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().noCollission()));
        block("steel_beam", () -> new SupportBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), false));
        block("stone_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("brick_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion(), VaultBlock.Profile.ARCH));
        block("iron_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), VaultBlock.Profile.ARCH));
        block("concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("reinforced_concrete", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 12.0F)));
        block("torch_bracket", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TORCH).noOcclusion().lightLevel(s -> 14), FacingBlock.Kind.BRACKET));
        block("beam_lamp", () -> new LampBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).noOcclusion().lightLevel(s -> 15)));
        block("rubble", () -> new RubbleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW).mapColor(net.minecraft.world.level.material.MapColor.STONE).sound(net.minecraft.world.level.block.SoundType.GRAVEL)));
        block("stone_half", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.HALF));
        block("stone_corner_in", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.CORNER_IN));
        block("stone_corner_out", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.CORNER_OUT));
        block("stone_slope", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.SLOPE));
        block("brick_half", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion(), VaultBlock.Profile.HALF));
        block("brick_corner_in", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion(), VaultBlock.Profile.CORNER_IN));
        block("brick_corner_out", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion(), VaultBlock.Profile.CORNER_OUT));
        block("brick_slope", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion(), VaultBlock.Profile.SLOPE));
        block("iron_half", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), VaultBlock.Profile.HALF));
        block("iron_corner_in", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), VaultBlock.Profile.CORNER_IN));
        block("iron_corner_out", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), VaultBlock.Profile.CORNER_OUT));
        block("iron_slope", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), VaultBlock.Profile.SLOPE));
        block("concrete_half", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.HALF));
        block("concrete_corner_in", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.CORNER_IN));
        block("concrete_corner_out", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.CORNER_OUT));
        block("concrete_slope", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.SLOPE));
        block("worn_concrete", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)));
        block("cracked_concrete", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)));
        block("hazard_concrete", () -> new HazardBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)));
        block("floor_plate", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)));
        block("grate_panel", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion(), FacingBlock.Kind.PANEL));
        block("duct", () -> new DuctBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
        block("cage_lamp", () -> new LampCageBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 15)));
        block("wall_bracket", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().noCollission(), FacingBlock.Kind.PANEL));
        block("anchor", () -> new FacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().noCollission(), FacingBlock.Kind.PANEL));
        block("hermo_door", () -> new Doors.Door(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
        block("hatch", () -> new Doors.Hatch(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
        block("grate_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
        block("grate_stairs", () -> new StairBlock(Blocks.IRON_BLOCK.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion()));
        block("red_cage_lamp", () -> new LampCageBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 12)));
        block("blue_cage_lamp", () -> new LampCageBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(s -> 12)));
        block("white_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("orange_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("magenta_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("light_blue_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("yellow_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("lime_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("pink_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("gray_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("light_gray_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("cyan_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("purple_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("blue_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("brown_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("green_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("red_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        block("black_concrete_arch", () -> new VaultBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).noOcclusion(), VaultBlock.Profile.ARCH));
        TOOLS.add(ITEMS.register("geo_hammer", () -> new GeoHammerItem(new Item.Properties().durability(250))));
        TOOLS.add(ITEMS.register("timber_hatchet", () -> new TimberHatchetItem(new Item.Properties().durability(200))));
        marker("red");
        marker("yellow");
        marker("green");
        marker("blue");
        marker("white");
        marker("black");
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.minesupports"))
                .icon(() -> new ItemStack(SUPPORTS.get(0).get()))
                .displayItems((parameters, output) -> {
                    SUPPORTS.forEach(item -> output.accept(item.get()));
                    EXTRAS.forEach(item -> output.accept(item.get()));
                    output.accept(STEEL_INGOT.get());
                    TOOLS.forEach(item -> output.accept(item.get()));
                })
                .build());
    }

    public MineSupports(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        SERIALIZERS.register(bus);
        TABS.register(bus);
        CollapseFx.register(bus);
    }
}
