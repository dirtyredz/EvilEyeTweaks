package io.github.dirtyredz.evileyetweaks.entity.pets;

/** Registers the pet rules' event listeners (the mixins in {@code mixin/} need no registration). */
public final class Pets {
    private Pets() {
    }

    public static void register() {
        PetIndex.register();
        PetTravel.register();
        InjuredPets.register();
        ShoulderPets.register();
    }
}
