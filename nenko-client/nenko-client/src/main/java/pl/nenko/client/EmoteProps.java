package pl.nenko.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;

/** Rekwizyty emotek (gitara, tuba z konfetti): pudelka w pikselach modelu, te same w grze i w podgladzie. */
public final class EmoteProps {
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/entity/emote_props.png");

    /** Pudelko; u, v = lewy gorny rog jego koloru w teksturze. */
    public record Box(int u, int v, float x, float y, float z, int w, int h, int d) {
    }

    public static final class Prop {
        /** true = w prawej rece, false = na tulowiu. */
        public final boolean onArm;
        public final float x;
        public final float y;
        public final float z;
        public final float roll;
        public final Box[] boxes;
        private ModelPart model;

        private Prop(boolean onArm, float x, float y, float z, float roll, Box... boxes) {
            this.onArm = onArm;
            this.x = x;
            this.y = y;
            this.z = z;
            this.roll = roll;
            this.boxes = boxes;
        }

        public ModelPart model() {
            if (model == null) {
                MeshDefinition mesh = new MeshDefinition();
                for (int i = 0; i < boxes.length; i++) {
                    Box b = boxes[i];
                    mesh.getRoot().addOrReplaceChild("box" + i,
                            CubeListBuilder.create().texOffs(b.u(), b.v()).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d()),
                            PartPose.offsetAndRotation(x, y, z, 0f, 0f, roll));
                }
                model = LayerDefinition.create(mesh, 64, 64).bakeRoot();
            }
            return model;
        }
    }

    private static final Prop GUITAR = new Prop(false, -1f, 9f, -3.2f, -0.45f,
            new Box(0, 0, -6f, -4f, -1f, 6, 8, 2),
            new Box(0, 0, 0f, -3f, -1f, 3, 6, 2),
            new Box(0, 16, -2f, -1f, -1.4f, 2, 2, 1),
            new Box(0, 16, -5f, -1f, -1.4f, 1, 2, 1),
            new Box(32, 0, 3f, -1f, -0.8f, 9, 2, 1),
            new Box(32, 16, 12f, -2f, -0.8f, 3, 4, 1));

    /** Prosta tuba w paski ze zlotymi obreczami i ciemnym wylotem. */
    private static final Prop POPPER = new Prop(true, -1f, 10f, 0f, 0f,
            new Box(32, 32, -2f, -2f, -2f, 4, 12, 4),
            new Box(0, 32, -2.5f, -2.6f, -2.5f, 5, 1, 5),
            new Box(0, 32, -2.5f, 9.4f, -2.5f, 5, 1, 5),
            new Box(0, 16, -1.5f, 9.6f, -1.5f, 3, 1, 3));

    /** Wylot tuby wzgledem jej zaczepienia (piksele modelu, wzdluz reki). */
    public static final float MUZZLE = 10.8f;

    private EmoteProps() {
    }

    public static Prop of(Emotes.Emote emote) {
        return emote == Emotes.Emote.GUITAR ? GUITAR : emote == Emotes.Emote.CONFETTI ? POPPER : null;
    }
}
