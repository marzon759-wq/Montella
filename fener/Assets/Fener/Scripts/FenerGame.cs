using System.Collections.Generic;
using UnityEngine;

namespace Fener
{
    public enum GameState { Ready, Playing, Dead }

    // Oyunun beyni. Sahnedeki boş bir objeye eklemen yeterli:
    // kamerayı, Fener'i, zemini, arka planı, sesleri ve yazıları kendisi kurar.
    public class FenerGame : MonoBehaviour
    {
        public static FenerGame I { get; private set; }

        [Header("Hız")]
        public float startSpeed = 6.5f;
        public float maxSpeed = 15f;
        [Tooltip("Saniyede ne kadar hızlansın")]
        public float acceleration = 0.12f;

        [Header("Zorluk")]
        [Tooltip("Kaç metre sonra en zor seviyeye ulaşılsın")]
        public float metersToMaxDifficulty = 1500f;

        public GameState State { get; private set; }
        public float Speed { get; private set; }
        public float RunStartTime { get; private set; }
        public int Coins { get; private set; }
        public int Score { get { return Mathf.FloorToInt(distance) + Coins * 10; } }

        const float GroundY = -3f;
        const float GroundBottom = -14f;

        class Segment { public GameObject root; public float endX; }

        Camera cam;
        Player player;
        float distance;
        int best;
        bool newBest;
        float deadTime;

        float nextX;
        float lastTopY;
        readonly List<Segment> segments = new List<Segment>();
        ParallaxLayer[] layers;

        AudioSource audioSource;
        AudioClip jumpSound, doubleJumpSound, coinSound, dieSound;

        GUIStyle bigStyle, smallStyle;
        int styleHeight;

        float HalfWidth { get { return cam.orthographicSize * cam.aspect; } }

        void Awake()
        {
            I = this;
            Application.targetFrameRate = 60; // Android varsayılan olarak 30'a kilitler
            Screen.sleepTimeout = SleepTimeout.NeverSleep;
            Screen.autorotateToPortrait = false;
            Screen.autorotateToPortraitUpsideDown = false;
            Screen.autorotateToLandscapeLeft = true;
            Screen.autorotateToLandscapeRight = true;
            Screen.orientation = ScreenOrientation.AutoRotation;

            best = PlayerPrefs.GetInt("fener_best", 0);

            SetupCamera();
            SetupAudio();
            SetupBackground();

            player = new GameObject("Fener").AddComponent<Player>();
            BuildStart();
            State = GameState.Ready;
            Speed = 0f;
        }

        void SetupCamera()
        {
            cam = Camera.main;
            if (cam == null)
            {
                var go = new GameObject("Main Camera");
                go.tag = "MainCamera";
                cam = go.AddComponent<Camera>();
                go.AddComponent<AudioListener>();
            }
            cam.orthographic = true;
            cam.orthographicSize = 5f;
            cam.clearFlags = CameraClearFlags.SolidColor;
            cam.backgroundColor = new Color(0.04f, 0.05f, 0.12f);
            cam.transform.position = new Vector3(0f, 0f, -10f);
        }

        void SetupAudio()
        {
            audioSource = gameObject.AddComponent<AudioSource>();
            audioSource.playOnAwake = false;
            jumpSound = Art.Tone("zipla", 380f, 760f, 0.12f, 0.25f, true);
            doubleJumpSound = Art.Tone("cift", 560f, 1100f, 0.12f, 0.22f, true);
            coinSound = Art.Tone("kivilcim", 1320f, 1760f, 0.09f, 0.2f, false);
            dieSound = Art.Tone("son", 420f, 60f, 0.6f, 0.3f, true);
        }

        // ----------------------------------------------------------------- Arka plan

        void SetupBackground()
        {
            // Ay: kameraya bağlı, hep aynı yerde durur
            var moonGlow = Art.NewSprite("AyIsigi", cam.transform, Art.SoftCircle, new Color(0.7f, 0.75f, 1f, 0.25f), -100);
            moonGlow.transform.localPosition = new Vector3(5.5f, 2.8f, 10f);
            moonGlow.transform.localScale = Vector3.one * 5f;
            var moon = Art.NewSprite("Ay", cam.transform, Art.Circle, new Color(0.88f, 0.9f, 1f), -99);
            moon.transform.localPosition = new Vector3(5.5f, 2.8f, 10f);
            moon.transform.localScale = Vector3.one * 1.4f;

            layers = new[]
            {
                MakeLayer("Yildizlar", 0.97f, SpawnStar),
                MakeLayer("UzakBinalar", 0.85f, (parent, x) => SpawnBuilding(parent, x, -1.2f, 2.2f, new Color(0.09f, 0.1f, 0.22f), -60)),
                MakeLayer("YakinBinalar", 0.6f, (parent, x) => SpawnBuilding(parent, x, -2.6f, 0.4f, new Color(0.06f, 0.065f, 0.15f), -50)),
            };
        }

        ParallaxLayer MakeLayer(string name, float factor, System.Func<Transform, float, float> spawn)
        {
            var layer = new GameObject(name).AddComponent<ParallaxLayer>();
            layer.factor = factor;
            layer.spawn = spawn;
            return layer;
        }

        float SpawnStar(Transform parent, float x)
        {
            float alpha = Random.Range(0.3f, 0.9f);
            var star = Art.NewSprite("Yildiz", parent, Art.Circle, new Color(1f, 1f, 1f, alpha), -105);
            star.transform.localPosition = new Vector3(x, Random.Range(-0.5f, 4.8f), 0f);
            star.transform.localScale = Vector3.one * Random.Range(0.04f, 0.11f);
            return Random.Range(0.3f, 1.1f);
        }

        float SpawnBuilding(Transform parent, float x, float minTop, float maxTop, Color color, int order)
        {
            float width = Random.Range(1.4f, 3.4f);
            float top = Random.Range(minTop, maxTop);
            const float bottom = -6f;

            var root = new GameObject("Bina").transform;
            root.SetParent(parent, false);
            root.localPosition = new Vector3(x + width * 0.5f, 0f, 0f);

            var block = Art.NewSprite("Govde", root, Art.Square, color, order);
            block.transform.localPosition = new Vector3(0f, (top + bottom) * 0.5f, 0f);
            block.transform.localScale = new Vector3(width, top - bottom, 1f);

            // Yanan pencereler
            var windowColor = new Color(1f, 0.8f, 0.4f, order < -55 ? 0.35f : 0.6f);
            for (float wy = top - 0.6f; wy > bottom + 1f; wy -= 0.7f)
            {
                for (float wx = -width * 0.5f + 0.4f; wx < width * 0.5f - 0.3f; wx += 0.6f)
                {
                    if (Random.value > 0.12f) continue;
                    var w = Art.NewSprite("Pencere", root, Art.Square, windowColor, order + 1);
                    w.transform.localPosition = new Vector3(wx, wy, 0f);
                    w.transform.localScale = new Vector3(0.22f, 0.3f, 1f);
                }
            }
            return width + Random.Range(0f, 0.6f);
        }

        // ----------------------------------------------------------------- Zemin

        void BuildStart()
        {
            foreach (var s in segments) Destroy(s.root);
            segments.Clear();

            nextX = -14f;
            lastTopY = GroundY;
            SpawnSegment(true);
            player.ResetAt(new Vector2(0f, GroundY + 0.45f));
            distance = 0f;
            Coins = 0;
            newBest = false;
        }

        void SpawnSegment(bool safe)
        {
            float difficulty = Mathf.Clamp01(nextX / metersToMaxDifficulty);
            float expectedSpeed = Mathf.Lerp(startSpeed, maxSpeed, difficulty);

            float gap = 0f;
            float width;
            float top;
            if (safe)
            {
                width = 30f;
                top = GroundY;
            }
            else
            {
                // Boşluk hızla birlikte büyür ama hep zıplanabilir kalır
                gap = Random.Range(1.6f, Mathf.Lerp(3.2f, 6f, difficulty));
                width = Random.Range(Mathf.Lerp(9f, 5f, difficulty), Mathf.Lerp(16f, 10f, difficulty));
                float rise = Random.Range(-1.5f, 1f);
                top = Mathf.Clamp(Mathf.Round((lastTopY + rise) * 2f) / 2f, GroundY - 1.5f, GroundY + 1.5f);
                // Yukarı çıkışlarda boşluğu biraz daralt
                if (top > lastTopY) gap = Mathf.Min(gap, expectedSpeed * 0.45f);
            }

            float x0 = nextX + gap;
            var root = new GameObject("Zemin").transform;
            root.position = new Vector3(x0, 0f, 0f);

            var ground = Art.NewSprite("Toprak", root, Art.Square, new Color(0.13f, 0.12f, 0.22f), 0);
            ground.transform.localPosition = new Vector3(width * 0.5f, (top + GroundBottom) * 0.5f, 0f);
            ground.transform.localScale = new Vector3(width, top - GroundBottom, 1f);
            ground.gameObject.AddComponent<BoxCollider2D>();

            var edge = Art.NewSprite("Kenar", root, Art.Square, new Color(0.55f, 0.45f, 0.85f), 1);
            edge.transform.localPosition = new Vector3(width * 0.5f, top - 0.08f, 0f);
            edge.transform.localScale = new Vector3(width, 0.16f, 1f);

            if (!safe) AddObstaclesAndCoins(root, width, top, difficulty);

            nextX = x0 + width;
            lastTopY = top;
            segments.Add(new Segment { root = root.gameObject, endX = nextX });
        }

        void AddObstaclesAndCoins(Transform root, float width, float top, float difficulty)
        {
            const float margin = 2.5f;
            bool hasSpike = width > 6f && Random.value < Mathf.Lerp(0.45f, 0.9f, difficulty);
            float spikeX = Random.Range(margin, width - margin);

            if (hasSpike)
            {
                int count = Random.value < difficulty ? Random.Range(2, 4) : 1;
                for (int i = 0; i < count; i++) AddSpike(root, spikeX + i * 0.7f, top);

                // Dikenin üstünden kavis çizen kıvılcımlar
                if (Random.value < 0.6f)
                {
                    float center = spikeX + (count - 1) * 0.35f;
                    for (int i = 0; i < 5; i++)
                    {
                        float t = i / 4f;
                        float cx = center + Mathf.Lerp(-2f, 2f, t);
                        float cy = top + 1.2f + Mathf.Sin(t * Mathf.PI) * 1.6f;
                        AddCoin(root, cx, cy);
                    }
                }
            }
            else if (Random.value < 0.6f)
            {
                float start = Random.Range(1.5f, Mathf.Max(1.5f, width - 5f));
                for (int i = 0; i < 5; i++) AddCoin(root, start + i * 0.9f, top + 0.7f);
            }
        }

        void AddSpike(Transform root, float x, float top)
        {
            var spike = Art.NewSprite("Diken", root, Art.Triangle, new Color(0.85f, 0.25f, 0.35f), 2);
            spike.transform.localPosition = new Vector3(x, top, 0f);
            spike.transform.localScale = new Vector3(0.75f, 0.9f, 1f);
            var hit = spike.gameObject.AddComponent<BoxCollider2D>();
            hit.isTrigger = true;
            hit.offset = new Vector2(0f, 0.35f);
            hit.size = new Vector2(0.45f, 0.6f); // görünenden biraz küçük: affedici
            spike.gameObject.AddComponent<Hazard>();
        }

        void AddCoin(Transform root, float x, float y)
        {
            var coin = Art.NewSprite("Kivilcim", root, Art.Circle, new Color(1f, 0.82f, 0.3f), 5);
            coin.transform.localPosition = new Vector3(x, y, 0f);
            coin.transform.localScale = Vector3.one * 0.42f;
            var glow = Art.NewSprite("Isik", coin.transform, Art.SoftCircle, new Color(1f, 0.7f, 0.2f, 0.35f), 4);
            glow.transform.localScale = Vector3.one * 3f;
            var hit = coin.gameObject.AddComponent<CircleCollider2D>();
            hit.isTrigger = true;
            hit.radius = 0.9f; // kolay toplansın
            coin.gameObject.AddComponent<Coin>();
        }

        // ----------------------------------------------------------------- Akış

        void Update()
        {
            if (FenerInput.Back()) Application.Quit();

            switch (State)
            {
                case GameState.Ready:
                    if (FenerInput.Pressed()) StartRun();
                    break;
                case GameState.Playing:
                    Speed = Mathf.Min(maxSpeed, Speed + acceleration * Time.deltaTime);
                    distance = Mathf.Max(distance, player.transform.position.x);
                    break;
                case GameState.Dead:
                    if (Time.time - deadTime > 0.7f && FenerInput.Pressed())
                    {
                        BuildStart();
                        foreach (var layer in layers) layer.Clear();
                        StartRun();
                    }
                    break;
            }
        }

        void StartRun()
        {
            State = GameState.Playing;
            Speed = startSpeed;
            RunStartTime = Time.time;
        }

        void LateUpdate()
        {
            float camX = State == GameState.Dead ? cam.transform.position.x : player.transform.position.x + HalfWidth * 0.55f;
            cam.transform.position = new Vector3(camX, 0f, -10f);

            while (nextX < camX + HalfWidth + 8f) SpawnSegment(false);
            for (int i = segments.Count - 1; i >= 0; i--)
            {
                if (segments[i].endX < camX - HalfWidth - 4f)
                {
                    Destroy(segments[i].root);
                    segments.RemoveAt(i);
                }
            }

            foreach (var layer in layers) layer.Tick(camX, HalfWidth);
        }

        public void OnCoin()
        {
            Coins++;
            audioSource.PlayOneShot(coinSound);
        }

        public void PlayJump(bool second)
        {
            audioSource.PlayOneShot(second ? doubleJumpSound : jumpSound);
        }

        public void OnPlayerDied()
        {
            State = GameState.Dead;
            Speed = 0f;
            deadTime = Time.time;
            audioSource.PlayOneShot(dieSound);
            if (Score > best)
            {
                best = Score;
                newBest = true;
                PlayerPrefs.SetInt("fener_best", best);
                PlayerPrefs.Save();
            }
        }

        // ----------------------------------------------------------------- Yazılar

        void OnGUI()
        {
            if (bigStyle == null || styleHeight != Screen.height)
            {
                styleHeight = Screen.height;
                bigStyle = new GUIStyle(GUI.skin.label) { fontSize = Screen.height / 11, fontStyle = FontStyle.Bold, alignment = TextAnchor.MiddleCenter };
                smallStyle = new GUIStyle(GUI.skin.label) { fontSize = Screen.height / 22, alignment = TextAnchor.UpperLeft };
            }

            float w = Screen.width, h = Screen.height;
            float pad = h * 0.03f;
            Rect safe = Screen.safeArea; // çentikli telefonlar için

            if (State != GameState.Ready)
            {
                smallStyle.alignment = TextAnchor.UpperLeft;
                Shadowed(new Rect(safe.x + pad, pad, w * 0.5f, h * 0.1f), Score.ToString(), smallStyle);
                Shadowed(new Rect(safe.x + pad, pad + h * 0.07f, w * 0.5f, h * 0.1f), "Kıvılcım: " + Coins, smallStyle);
            }
            smallStyle.alignment = TextAnchor.UpperRight;
            Shadowed(new Rect(safe.xMax - pad - w * 0.5f, pad, w * 0.5f, h * 0.1f), "En iyi: " + best, smallStyle);
            smallStyle.alignment = TextAnchor.MiddleCenter;

            if (State == GameState.Ready)
            {
                Shadowed(new Rect(0, h * 0.18f, w, h * 0.2f), "FENER", bigStyle);
                Shadowed(new Rect(0, h * 0.42f, w, h * 0.1f), "Başlamak için dokun", smallStyle);
                Shadowed(new Rect(0, h * 0.52f, w, h * 0.1f), "Dokun: zıpla  •  Havada tekrar dokun: çift zıpla", smallStyle);
            }
            else if (State == GameState.Dead)
            {
                var old = GUI.color;
                GUI.color = new Color(0f, 0f, 0f, 0.45f);
                GUI.DrawTexture(new Rect(0, 0, w, h), Texture2D.whiteTexture);
                GUI.color = old;

                Shadowed(new Rect(0, h * 0.2f, w, h * 0.2f), "Söndün!", bigStyle);
                Shadowed(new Rect(0, h * 0.42f, w, h * 0.1f), "Skor: " + Score + (newBest ? "   (Yeni rekor!)" : ""), smallStyle);
                if (Time.time - deadTime > 0.7f)
                    Shadowed(new Rect(0, h * 0.55f, w, h * 0.1f), "Tekrar denemek için dokun", smallStyle);
            }
        }

        static void Shadowed(Rect r, string text, GUIStyle style)
        {
            float o = Mathf.Max(1f, style.fontSize / 18f);
            style.normal.textColor = new Color(0f, 0f, 0f, 0.7f);
            GUI.Label(new Rect(r.x + o, r.y + o, r.width, r.height), text, style);
            style.normal.textColor = Color.white;
            GUI.Label(r, text, style);
        }
    }
}
