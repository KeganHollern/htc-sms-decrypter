/*
 * Cf -- HTC "InsecureSHA1PRNGKeyDerivator" reimplementation.
 *
 * HTC's Sense "Messages" app derives the AES key for its SMS backups by seeding an
 * Apache-Harmony-style SHA1PRNG with the password bytes and squeezing out N bytes.
 * This class is a clean, standalone reimplementation of that (public, well-known)
 * SHA1PRNG-based key derivator.
 *
 *   Cf.a(passwordBytes, 24)  ->  24-byte (AES-192) key
 *
 * Verified to be byte-for-byte identical to an independent reimplementation.
 */
public class Cf {
    private static final int[] f6275a = {Integer.MIN_VALUE, 8388608, 32768, 128};
    private static final int[] f6276b = {0, 40, 48, 56};
    private static final int[] f6277c = {0, 8, 16, 24};
    private static final int[] f6278d = {0, 24, 16, 8};
    private static final int[] e = {-1, 16777215, 65535, 255};
    private transient int[] f = new int[87];
    private transient long g;
    private transient int[] h;
    private transient byte[] i;
    private transient int j;
    private transient long k;
    private transient int l;

    /** Derive a {@code length}-byte key from {@code seed} (the password bytes). */
    public static byte[] a(byte[] seed, int length) {
        Cf cf = new Cf();
        cf.c(seed);
        byte[] out = new byte[length];
        cf.a(out);
        return out;
    }

    private Cf() {
        this.f[82] = 1732584193;
        this.f[83] = -271733879;
        this.f[84] = -1732584194;
        this.f[85] = 271733878;
        this.f[86] = -1009589776;
        this.g = 0L;
        this.h = new int[37];
        this.i = new byte[20];
        this.j = 20;
        this.k = 0L;
        this.l = 0;
    }

    private void b(byte[] bArr) {
        a(this.f, bArr, 0, bArr.length - 1);
        this.g += (long) bArr.length;
    }

    private void c(byte[] bArr) {
        if (bArr == null) {
            throw new NullPointerException("seed == null");
        }
        if (this.l == 2) {
            System.arraycopy(this.h, 0, this.f, 82, 5);
        }
        this.l = 1;
        if (bArr.length != 0) {
            b(bArr);
        }
    }

    protected synchronized void a(byte[] bArr) {
        int i;
        if (bArr == null) {
            throw new NullPointerException("bytes == null");
        }
        int i2 = this.f[81] == 0 ? 0 : (this.f[81] + 7) >> 2;
        if (this.l == 0) {
            throw new IllegalStateException("No seed supplied!");
        }
        if (this.l == 1) {
            System.arraycopy(this.f, 82, this.h, 0, 5);
            for (int i3 = i2 + 3; i3 < 18; i3++) {
                this.f[i3] = 0;
            }
            long j = (this.g << 3) + 64;
            if (this.f[81] < 48) {
                this.f[14] = (int) (j >>> 32);
                this.f[15] = (int) (j & (-1));
            } else {
                this.h[19] = (int) (j >>> 32);
                this.h[20] = (int) (j & (-1));
            }
            this.j = 20;
        }
        this.l = 2;
        if (bArr.length != 0) {
            int length = 20 - this.j < bArr.length - 0 ? 20 - this.j : bArr.length - 0;
            if (length > 0) {
                System.arraycopy(this.i, this.j, bArr, 0, length);
                this.j += length;
                i = length + 0;
            } else {
                i = 0;
            }
            if (i < bArr.length) {
                int i4 = this.f[81] & 3;
                do {
                    if (i4 == 0) {
                        this.f[i2] = (int) (this.k >>> 32);
                        this.f[i2 + 1] = (int) (this.k & (-1));
                        this.f[i2 + 2] = f6275a[0];
                    } else {
                        int[] iArr = this.f;
                        iArr[i2] = iArr[i2] | ((int) ((this.k >>> f6276b[i4]) & ((long) e[i4])));
                        this.f[i2 + 1] = (int) ((this.k >>> f6277c[i4]) & (-1));
                        this.f[i2 + 2] = (int) ((this.k << f6278d[i4]) | ((long) f6275a[i4]));
                    }
                    if (this.f[81] > 48) {
                        this.h[5] = this.f[16];
                        this.h[6] = this.f[17];
                    }
                    a(this.f);
                    if (this.f[81] > 48) {
                        System.arraycopy(this.f, 0, this.h, 21, 16);
                        System.arraycopy(this.h, 5, this.f, 0, 16);
                        a(this.f);
                        System.arraycopy(this.h, 21, this.f, 0, 16);
                    }
                    this.k++;
                    int i5 = 0;
                    for (int i6 = 0; i6 < 5; i6++) {
                        int i7 = this.f[i6 + 82];
                        this.i[i5] = (byte) (i7 >>> 24);
                        this.i[i5 + 1] = (byte) (i7 >>> 16);
                        this.i[i5 + 2] = (byte) (i7 >>> 8);
                        this.i[i5 + 3] = (byte) i7;
                        i5 += 4;
                    }
                    this.j = 0;
                    int length2 = 20 < bArr.length - i ? 20 : bArr.length - i;
                    if (length2 > 0) {
                        System.arraycopy(this.i, 0, bArr, i, length2);
                        i += length2;
                        this.j = length2 + this.j;
                    }
                } while (i < bArr.length);
            }
        }
    }

    private static void a(int[] iArr) {
        int i = 60;
        int i2 = iArr[82];
        int i3 = iArr[83];
        int i4 = iArr[84];
        int i5 = iArr[85];
        int i6 = iArr[86];
        for (int i7 = 16; i7 < 80; i7++) {
            int i8 = ((iArr[i7 - 3] ^ iArr[i7 - 8]) ^ iArr[i7 - 14]) ^ iArr[i7 - 16];
            iArr[i7] = (i8 >>> 31) | (i8 << 1);
        }
        int i9 = i6;
        int i10 = i5;
        int i11 = i4;
        int i12 = i3;
        int i13 = i2;
        int i14 = 0;
        while (i14 < 20) {
            int i15 = ((i13 << 5) | (i13 >>> 27)) + ((i12 & i11) | ((i12 ^ (-1)) & i10)) + i9 + iArr[i14] + 1518500249;
            i14++;
            i9 = i10;
            i10 = i11;
            i11 = (i12 >>> 2) | (i12 << 30);
            i12 = i13;
            i13 = i15;
        }
        int i16 = i9;
        int i17 = i10;
        int i18 = i11;
        int i19 = i12;
        int i20 = i13;
        int i21 = 20;
        while (i21 < 40) {
            int i22 = ((i20 << 5) | (i20 >>> 27)) + ((i19 ^ i18) ^ i17) + i16 + iArr[i21] + 1859775393;
            i21++;
            i16 = i17;
            i17 = i18;
            i18 = (i19 >>> 2) | (i19 << 30);
            i19 = i20;
            i20 = i22;
        }
        int i23 = i16;
        int i24 = i17;
        int i25 = i18;
        int i26 = i19;
        int i27 = i20;
        int i28 = 40;
        while (i28 < 60) {
            int i29 = ((i27 << 5) | (i27 >>> 27)) + ((i26 & i25) | (i26 & i24) | (i25 & i24)) + ((i23 + iArr[i28]) - 1894007588);
            i28++;
            i23 = i24;
            i24 = i25;
            i25 = (i26 >>> 2) | (i26 << 30);
            i26 = i27;
            i27 = i29;
        }
        while (i < 80) {
            int i30 = ((i27 << 5) | (i27 >>> 27)) + ((i26 ^ i25) ^ i24) + ((i23 + iArr[i]) - 899497514);
            int i31 = (i26 << 30) | (i26 >>> 2);
            i++;
            i26 = i27;
            i27 = i30;
            i23 = i24;
            i24 = i25;
            i25 = i31;
        }
        iArr[82] = iArr[82] + i27;
        iArr[83] = i26 + iArr[83];
        iArr[84] = i25 + iArr[84];
        iArr[85] = i24 + iArr[85];
        iArr[86] = i23 + iArr[86];
    }

    private static void a(int[] iArr, byte[] bArr, int i, int i2) {
        int i3 = iArr[81];
        int i4 = i3 >> 2;
        int i5 = i3 & 3;
        iArr[81] = (((i3 + i2) - i) + 1) & 63;
        if (i5 != 0) {
            while (i <= i2 && i5 < 4) {
                iArr[i4] = iArr[i4] | ((bArr[i] & 255) << ((3 - i5) << 3));
                i5++;
                i++;
            }
            if (i5 == 4 && (i4 = i4 + 1) == 16) {
                a(iArr);
                i4 = 0;
            }
            if (i > i2) {
                return;
            }
        }
        int i6 = ((i2 - i) + 1) >> 2;
        int i7 = 0;
        int i8 = i4;
        while (i7 < i6) {
            iArr[i8] = ((bArr[i] & 255) << 24) | ((bArr[i + 1] & 255) << 16) | ((bArr[i + 2] & 255) << 8) | (bArr[i + 3] & 255);
            i += 4;
            int i9 = i8 + 1;
            if (i9 >= 16) {
                a(iArr);
                i9 = 0;
            }
            i7++;
            i8 = i9;
        }
        int i10 = (i2 - i) + 1;
        if (i10 != 0) {
            int i11 = (bArr[i] & 255) << 24;
            if (i10 != 1) {
                i11 |= (bArr[i + 1] & 255) << 16;
                if (i10 != 2) {
                    i11 |= (bArr[i + 2] & 255) << 8;
                }
            }
            iArr[i8] = i11;
        }
    }
}
