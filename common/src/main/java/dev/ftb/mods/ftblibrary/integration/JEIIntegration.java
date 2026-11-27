package dev.ftb.mods.ftblibrary.integration;

import dev.ftb.mods.ftblibrary.FTBLibrary;
import dev.ftb.mods.ftblibrary.client.FTBLibraryClient;
import dev.ftb.mods.ftblibrary.client.config.gui.resource.ResourceSearchMode;
import dev.ftb.mods.ftblibrary.client.config.gui.resource.SelectItemStackScreen;
import dev.ftb.mods.ftblibrary.client.config.gui.resource.SelectableResource;
import com.mojang.blaze3d.platform.InputConstants;
import dev.ftb.mods.ftblibrary.client.gui.IScreenWrapper;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.util.PositionedIngredient;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.integration.platform.JeiShim;
import dev.ftb.mods.ftblibrary.platform.Platform;
import dev.ftb.mods.ftblibrary.platform.fluid.FluidStack;
import dev.ftb.mods.ftblibrary.sidebar.SidebarGroupGuiButton;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.ingredients.IIngredientTypeWithSubtypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiKeyMappings;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Collections;
import java.util.Optional;
import java.util.ServiceLoader;

@JeiPlugin
public class JEIIntegration implements IModPlugin, IGlobalGuiHandler {
    // Only loads if the plugin is loaded meaning JEI is in-scope
    private final JeiShim xmod = ServiceLoader.load(JeiShim.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No platform integrations found!"));

    @Nullable
    public static IJeiRuntime runtime = null;

    private static final TagKey<Item> HIDDEN = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath("c", "hidden_from_recipe_viewers"));

    private static final ResourceSearchMode<ItemStack> JEI_ITEMS = new ResourceSearchMode<>() {
        @Override
        public Icon<?> getIcon() {
            return ItemIcon.ofItem(Items.APPLE);
        }

        @Override
        public MutableComponent getDisplayName() {
            return Component.translatable("ftblibrary.select_item.list_mode.jei");
        }

        @Override
        public Collection<? extends SelectableResource<ItemStack>> getAllResources() {
            return runtime == null ?
                    Collections.emptySet() :
                    runtime.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream()
                    .filter(s -> !s.is(HIDDEN))
                    .map(SelectableResource::item)
                    .toList();

        }
    };

    static {
        SelectItemStackScreen.KNOWN_MODES.prependMode(JEI_ITEMS);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime r) {
        runtime = r;
    }

    /**
     * Handle JEI's "show recipe" (default R) / "show uses" (default U) keys for the ingredient under the mouse in
     * an FTB screen. FTB screens are plain {@code Screen}s, so JEI's own container-screen handler never sees them.
     * <p>
     * The keys are read from JEI's own key mappings so player rebinds are respected, and the decoration is done with
     * a focus: {@code OUTPUT} for "how do I make this" and {@code INPUT} for "where is this used".
     *
     * @return true if the key was a JEI recipe key and the lookup was opened
     */
    public static boolean handleIngredientKey(Key key, Object ingredient) {
        if (runtime == null) {
            return false;
        }

        IJeiKeyMappings keyMappings = runtime.getKeyMappings();
        InputConstants.Key input = key.getInputMapping();
        RecipeIngredientRole role;
        if (!keyMappings.getShowRecipe().isUnbound() && keyMappings.getShowRecipe().isActiveAndMatches(input)) {
            role = RecipeIngredientRole.OUTPUT;
        } else if (!keyMappings.getShowUses().isUnbound() && keyMappings.getShowUses().isActiveAndMatches(input)) {
            role = RecipeIngredientRole.INPUT;
        } else {
            return false;
        }

        return runtime.getIngredientManager().createTypedIngredient(ingredient, false)
                .map(typed -> {
                    IFocus<?> focus = runtime.getJeiHelpers().getFocusFactory().createFocus(role, typed);
                    runtime.getRecipesGui().show(List.<IFocus<?>>of(focus));
                    return true;
                })
                .orElse(false);
    }

    @Override
    public Identifier getPluginUid() {
        return FTBLibrary.id("jei");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGlobalGuiHandler(this);
    }

    @Override
    public Collection<Rect2i> getGuiExtraAreas() {
        var currentScreen = Minecraft.getInstance().gui.screen();

        if (FTBLibraryClient.areButtonsVisible(currentScreen)) {
            return Collections.singleton(SidebarGroupGuiButton.lastDrawnArea);
        }

        return Collections.emptySet();
    }

    @Override
    public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory builder, double mouseX, double mouseY) {
        var currentScreen = Minecraft.getInstance().gui.screen();

        if (runtime != null && currentScreen instanceof IScreenWrapper wrapper && wrapper.getGui().getIngredientUnderMouse().isPresent()) {
            PositionedIngredient underMouse = wrapper.getGui().getIngredientUnderMouse().get();
            if (underMouse.ingredient() instanceof ItemStack stack) {
                Optional<ITypedIngredient<ItemStack>> typed = runtime.getIngredientManager().createTypedIngredient(VanillaTypes.ITEM_STACK, stack, false);
                if (typed.isPresent()) {
                    return Optional.of(new ClickableIngredient<>(typed.get(), underMouse.area()));
                }
            } else if (underMouse.ingredient() instanceof FluidStack ourFluidStack) {
                Optional<ITypedIngredient<FluidStack>> typed = runtime.getIngredientManager().createTypedIngredient(FLUID_STACK, ourFluidStack, false);
                if (typed.isPresent()) {
                    return Optional.of(new JEIIntegration.ClickableIngredient<>(typed.get(), underMouse.area()));
                }
            } else {
                // Allow us to fallback onto Fluid handlers for the native implementations
                return xmod.getClickableIngredientUnderMouse(runtime, underMouse);
            }
        }

        return Optional.empty();
    }

    public record ClickableIngredient<T>(ITypedIngredient<T> typedStack,
                                         Rect2i clickedArea) implements IClickableIngredient<T> {
        @Override
        public ITypedIngredient<T> getTypedIngredient() {
            return typedStack;
        }

        @Override
        public Rect2i getArea() {
            return clickedArea;
        }
    }

    public static final IIngredientTypeWithSubtypes<Fluid, FluidStack> FLUID_STACK = new IIngredientTypeWithSubtypes<>() {
        @Override
        public String getUid() {
            return "ftb_fluid_stack";
        }

        @Override
        public Class<? extends FluidStack> getIngredientClass() {
            return FluidStack.class;
        }

        @Override
        public Class<? extends Fluid> getIngredientBaseClass() {
            return Fluid.class;
        }

        @Override
        public Fluid getBase(FluidStack ingredient) {
            return ingredient.fluid();
        }

        @Override
        public FluidStack getDefaultIngredient(Fluid base) {
            return new FluidStack(base, Platform.get().misc().bucketFluidAmount());
        }
    };
}
