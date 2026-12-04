package team.creative.littletiles.common.math.face;

import java.util.ArrayList;
import net.minecraft.world.level.block.state.BlockState;
import team.creative.creativecore.common.util.math.base.Facing;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.math.box.LittleBox;
import team.creative.littletiles.common.structure.attribute.LittleStructureAttribute;

/** Immutable materials and footprints on the outer six planes, published when tiles change. */
public final class TileFaceMaterials {
    private final Face[] faces = new Face[Facing.VALUES.length];
    public final BlockState uniformExterior;

    public TileFaceMaterials(BETiles tiles) {
        for (Facing face : Facing.VALUES)
            faces[face.ordinal()] = find(tiles, face);
        BlockState uniform = faces[0] == null ? null : faces[0].state;
        for (int i = 1; uniform != null && i < faces.length; i++)
            if (faces[i] == null || faces[i].state != uniform)
                uniform = null;
        uniformExterior = uniform;
    }

    public Face get(Facing face) {
        return faces[face.ordinal()];
    }

    private record Rect(double u0, double v0, double u1, double v1) {
        private boolean touches(int du, int dv) {
            return (du == 0 || (du < 0 ? u0 == 0 : u1 == 1))
                && (dv == 0 || (dv < 0 ? v0 == 0 : v1 == 1));
        }

        private boolean overlaps(Rect other, int du, int dv) {
            return (du != 0 || u0 < other.u1 && other.u0 < u1)
                && (dv != 0 || v0 < other.v1 && other.v0 < v1);
        }
    }

    public static final class Face {
        public final BlockState state;
        // A null footprint denotes the entire unit square.
        private final Rect[] footprint;
        private final int contacts;

        private Face(BlockState state, Rect[] footprint) {
            this.state = state;
            this.footprint = footprint;
            int mask = 0;
            if (footprint != null)
                for (Rect rect : footprint)
                    for (int du = -1; du <= 1; du++)
                        for (int dv = -1; dv <= 1; dv++)
                            if (rect.touches(du, dv))
                                mask |= bit(du, dv);
            contacts = footprint == null ? 0x1ff : mask;
        }

        private static int bit(int du, int dv) {
            return 1 << ((du + 1) * 3 + dv + 1);
        }

        /** Offset in the plane for CTM, or (0, 0) for opposing contact faces. A null peer is a full plane. */
        public boolean touches(Face peer, int du, int dv) {
            if ((contacts & bit(du, dv)) == 0)
                return false;
            if (peer == null)
                return true;
            if ((peer.contacts & bit(-du, -dv)) == 0)
                return false;
            if (footprint == null || peer.footprint == null || (du != 0 && dv != 0))
                return true;
            for (Rect a : footprint)
                if (a.touches(du, dv))
                    for (Rect b : peer.footprint)
                        if (b.touches(-du, -dv) && a.overlaps(b, du, dv))
                            return true;
            return false;
        }
    }

    private static Face find(BETiles tiles, Facing face) {
        BlockState state = null;
        boolean full = false;
        ArrayList<Rect> partial = null;
        for (var entry : tiles.allTiles()) {
            var grid = entry.key.getGrid();
            double size = grid.count;
            for (var box : entry.value) {
                if (!box.isFaceAtEdge(grid, face))
                    continue;
                var material = entry.value.getState();
                if (box.getClass() != LittleBox.class || entry.value.color != -1 || material.isAir()
                        || (entry.key.isStructure() && (LittleStructureAttribute.extraRendering(entry.key.getAttribute())
                                || LittleStructureAttribute.tickRendering(entry.key.getAttribute())))
                        || (state != null && material != state))
                    return null;
                state = material;
                if (full)
                    continue;
                int u0 = box.getMin(face.one()), v0 = box.getMin(face.two());
                int u1 = box.getMax(face.one()), v1 = box.getMax(face.two());
                if (u0 == 0 && v0 == 0 && u1 == size && v1 == size)
                    full = true;
                else {
                    if (partial == null)
                        partial = new ArrayList<>();
                    partial.add(new Rect(u0 / size, v0 / size, u1 / size, v1 / size));
                }
            }
        }
        if (state == null)
            return null;
        return new Face(state, full ? null : partial.toArray(Rect[]::new));
    }
}
