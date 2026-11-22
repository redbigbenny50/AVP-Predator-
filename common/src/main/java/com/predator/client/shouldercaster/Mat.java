package com.predator.client.shouldercaster;

/**
 * A plain 4x4 matrix, row-major, for posing the shoulder caster - small on purpose, with no Minecraft or JOML types, so
 * the pose can be worked out and checked outside the game.
 */
public final class Mat {

    final double[] m;

    private Mat(double[] m) {
        this.m = m;
    }

    /** {@return the identity} */
    public static Mat identity() {
        return new Mat(new double[] { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1 });
    }

    /**
     * {@return a translation}
     *
     * @param x x
     * @param y y
     * @param z z
     */
    public static Mat translation(double x, double y, double z) {
        return new Mat(new double[] { 1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1 });
    }

    /**
     * {@return Z, then Y, then X - the rotation applied to a point is X first} Degrees.
     *
     * @param z about z
     * @param y about y
     * @param x about x
     */
    public static Mat rotationZYX(double z, double y, double x) {
        return rotationZ(z).mul(rotationY(y)).mul(rotationX(x));
    }

    /**
     * {@return a rotation about x}
     *
     * @param degrees the angle
     */
    public static Mat rotationX(double degrees) {
        var r = Math.toRadians(degrees);
        var c = Math.cos(r);
        var s = Math.sin(r);
        return new Mat(new double[] { 1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1 });
    }

    /**
     * {@return a rotation about y}
     *
     * @param degrees the angle
     */
    public static Mat rotationY(double degrees) {
        var r = Math.toRadians(degrees);
        var c = Math.cos(r);
        var s = Math.sin(r);
        return new Mat(new double[] { c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1 });
    }

    /**
     * {@return a rotation about z}
     *
     * @param degrees the angle
     */
    public static Mat rotationZ(double degrees) {
        var r = Math.toRadians(degrees);
        var c = Math.cos(r);
        var s = Math.sin(r);
        return new Mat(new double[] { c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1 });
    }

    /**
     * {@return a rotation about any axis through the origin} Degrees; the axis need not be unit length.
     *
     * @param x       axis x
     * @param y       axis y
     * @param z       axis z
     * @param degrees the angle
     */
    public static Mat rotationAxis(double x, double y, double z, double degrees) {
        var length = Math.sqrt(x * x + y * y + z * z);

        if (length < 1.0E-9) {
            return identity();
        }

        x /= length;
        y /= length;
        z /= length;
        var r = Math.toRadians(degrees);
        var c = Math.cos(r);
        var s = Math.sin(r);
        var t = 1 - c;

        return new Mat(
            new double[] {
                t * x * x + c,
                t * x * y - s * z,
                t * x * z + s * y,
                0,
                t * x * y + s * z,
                t * y * y + c,
                t * y * z - s * x,
                0,
                t * x * z - s * y,
                t * y * z + s * x,
                t * z * z + c,
                0,
                0,
                0,
                0,
                1
            }
        );
    }

    /**
     * {@return this times another}
     *
     * @param other the right-hand matrix
     */
    public Mat mul(Mat other) {
        var out = new double[16];

        for (var row = 0; row < 4; row++) {
            for (var col = 0; col < 4; col++) {
                var sum = 0.0D;

                for (var k = 0; k < 4; k++) {
                    sum += m[row * 4 + k] * other.m[k * 4 + col];
                }

                out[row * 4 + col] = sum;
            }
        }

        return new Mat(out);
    }

    /**
     * {@return a point moved by this matrix}
     *
     * @param x x
     * @param y y
     * @param z z
     */
    public double[] point(double x, double y, double z) {
        return new double[] {
            m[0] * x + m[1] * y + m[2] * z + m[3],
            m[4] * x + m[5] * y + m[6] * z + m[7],
            m[8] * x + m[9] * y + m[10] * z + m[11]
        };
    }

    /**
     * {@return a direction taken back through this matrix's rotation - its transpose, so only for a rigid matrix (turns
     * and moves, no scale), which every bone here is}
     *
     * @param x the direction's x
     * @param y the direction's y
     * @param z the direction's z
     */
    public double[] inverseDirection(double x, double y, double z) {
        return new double[] { m[0] * x + m[4] * y + m[8] * z, m[1] * x + m[5] * y + m[9] * z, m[2] * x + m[6] * y + m[10] * z };
    }

    /**
     * {@return a direction turned by this matrix} The translation is ignored.
     *
     * @param x x
     * @param y y
     * @param z z
     */
    public double[] direction(double x, double y, double z) {
        return new double[] { m[0] * x + m[1] * y + m[2] * z, m[4] * x + m[5] * y + m[6] * z, m[8] * x + m[9] * y + m[10] * z };
    }
}
