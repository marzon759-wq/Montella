using UnityEngine;

namespace Fener
{
    // Oyundaki tüm şekiller ve sesler burada kodla üretilir.
    // Böylece hiçbir resim ya da ses dosyası gerekmez.
    public static class Art
    {
        static Sprite square, circle, softCircle, triangle;

        public static Sprite Square
        {
            get
            {
                if (square == null) square = Make(8, (u, v) => 1f, new Vector2(0.5f, 0.5f));
                return square;
            }
        }

        public static Sprite Circle
        {
            get
            {
                if (circle == null)
                    circle = Make(64, (u, v) =>
                    {
                        float d = Vector2.Distance(new Vector2(u, v), new Vector2(0.5f, 0.5f)) * 2f;
                        return Mathf.Clamp01((1f - d) * 32f);
                    }, new Vector2(0.5f, 0.5f));
                return circle;
            }
        }

        // Kenarlara doğru yumuşakça kaybolan daire (ışık parıltısı için).
        public static Sprite SoftCircle
        {
            get
            {
                if (softCircle == null)
                    softCircle = Make(64, (u, v) =>
                    {
                        float d = Vector2.Distance(new Vector2(u, v), new Vector2(0.5f, 0.5f)) * 2f;
                        float a = Mathf.Clamp01(1f - d);
                        return a * a;
                    }, new Vector2(0.5f, 0.5f));
                return softCircle;
            }
        }

        // Ucu yukarıda üçgen (diken). Pivotu alt orta: yere koyması kolay.
        public static Sprite Triangle
        {
            get
            {
                if (triangle == null)
                    triangle = Make(64, (u, v) =>
                    {
                        float halfWidth = 0.5f * (1f - v);
                        return Mathf.Clamp01((halfWidth - Mathf.Abs(u - 0.5f)) * 64f);
                    }, new Vector2(0.5f, 0f));
                return triangle;
            }
        }

        static Sprite Make(int size, System.Func<float, float, float> alpha, Vector2 pivot)
        {
            var tex = new Texture2D(size, size, TextureFormat.RGBA32, false);
            tex.wrapMode = TextureWrapMode.Clamp;
            tex.filterMode = FilterMode.Bilinear;
            var pixels = new Color32[size * size];
            for (int y = 0; y < size; y++)
            {
                for (int x = 0; x < size; x++)
                {
                    float u = (x + 0.5f) / size;
                    float v = (y + 0.5f) / size;
                    byte a = (byte)Mathf.RoundToInt(Mathf.Clamp01(alpha(u, v)) * 255f);
                    pixels[y * size + x] = new Color32(255, 255, 255, a);
                }
            }
            tex.SetPixels32(pixels);
            tex.Apply();
            // pixelsPerUnit = size: her şekil dünyada 1x1 birim boyutunda.
            return Sprite.Create(tex, new Rect(0, 0, size, size), pivot, size);
        }

        // Basit bir "bip" sesi üretir: frekans f0'dan f1'e kayar.
        public static AudioClip Tone(string name, float f0, float f1, float duration, float volume, bool squareWave)
        {
            const int rate = 44100;
            int n = Mathf.Max(1, (int)(rate * duration));
            var data = new float[n];
            float phase = 0f;
            for (int i = 0; i < n; i++)
            {
                float t = (float)i / n;
                float f = Mathf.Lerp(f0, f1, t);
                phase += 2f * Mathf.PI * f / rate;
                float s = Mathf.Sin(phase);
                if (squareWave) s = s >= 0f ? 0.6f : -0.6f;
                float attack = Mathf.Min(1f, i / (rate * 0.005f));
                float envelope = attack * (1f - t) * (1f - t);
                data[i] = s * envelope * volume;
            }
            var clip = AudioClip.Create(name, n, 1, rate, false);
            clip.SetData(data, 0);
            return clip;
        }

        // Yeni bir sprite nesnesi oluşturur.
        public static SpriteRenderer NewSprite(string name, Transform parent, Sprite sprite, Color color, int order)
        {
            var go = new GameObject(name);
            go.transform.SetParent(parent, false);
            var sr = go.AddComponent<SpriteRenderer>();
            sr.sprite = sprite;
            sr.color = color;
            sr.sortingOrder = order;
            return sr;
        }
    }
}
