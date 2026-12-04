using System.Collections.Generic;
using UnityEngine;

namespace Fener
{
    // Fener: koşan küçük ışık ruhu. Dokun = zıpla, havadayken tekrar dokun = çift zıplama.
    // Parmağını erken kaldırırsan daha alçak zıplar.
    public class Player : MonoBehaviour
    {
        [Header("Zıplama")]
        public float jumpVelocity = 13f;
        public int maxJumps = 2;
        public float gravityScale = 3.5f;
        [Tooltip("Parmağı erken kaldırınca yukarı hızın ne kadarı kalsın")]
        public float jumpCut = 0.5f;
        [Tooltip("Kenardan düştükten sonra hâlâ zıplayabileceğin süre (saniye)")]
        public float coyoteTime = 0.1f;
        [Tooltip("Yere değmeden hemen önce yapılan dokunuşu hatırlama süresi (saniye)")]
        public float jumpBuffer = 0.12f;

        public bool Alive { get; private set; }

        Rigidbody2D rb;
        BoxCollider2D box;
        Transform body;
        SpriteRenderer bodyRenderer, glowRenderer;
        readonly List<Collider2D> groundHits = new List<Collider2D>();
        ContactFilter2D solidOnly;

        int jumpsUsed;
        float lastGroundedTime = -10f;
        float lastPressedTime = -10f;
        bool canCutJump;

        static readonly Color BodyColor = new Color(1f, 0.86f, 0.42f);
        static readonly Color GlowColor = new Color(1f, 0.65f, 0.2f, 0.35f);

        void Awake()
        {
            rb = gameObject.AddComponent<Rigidbody2D>();
            rb.gravityScale = gravityScale;
            rb.freezeRotation = true;
            rb.interpolation = RigidbodyInterpolation2D.Interpolate;
            rb.collisionDetectionMode = CollisionDetectionMode2D.Continuous;

            box = gameObject.AddComponent<BoxCollider2D>();
            box.size = new Vector2(0.7f, 0.7f);
            box.edgeRadius = 0.05f;
            var slippery = new PhysicsMaterial2D("Kaygan") { friction = 0f, bounciness = 0f };
            box.sharedMaterial = slippery;

            solidOnly = new ContactFilter2D();
            solidOnly.useTriggers = false;

            // Görünüm: parıltı + gövde + iki göz
            glowRenderer = Art.NewSprite("Parilti", transform, Art.SoftCircle, GlowColor, 9);
            glowRenderer.transform.localScale = Vector3.one * 3.2f;

            bodyRenderer = Art.NewSprite("Govde", transform, Art.Circle, BodyColor, 10);
            body = bodyRenderer.transform;
            body.localScale = Vector3.one * 0.85f;

            var eyeColor = new Color(0.18f, 0.1f, 0.05f);
            var eye1 = Art.NewSprite("Goz1", body, Art.Circle, eyeColor, 11).transform;
            eye1.localPosition = new Vector3(0.08f, 0.1f, 0f);
            eye1.localScale = Vector3.one * 0.16f;
            var eye2 = Art.NewSprite("Goz2", body, Art.Circle, eyeColor, 11).transform;
            eye2.localPosition = new Vector3(0.3f, 0.1f, 0f);
            eye2.localScale = Vector3.one * 0.16f;

            Alive = true;
        }

        Vector2 Velocity
        {
#if UNITY_6000_0_OR_NEWER
            get { return rb.linearVelocity; }
            set { rb.linearVelocity = value; }
#else
            get { return rb.velocity; }
            set { rb.velocity = value; }
#endif
        }

        public void ResetAt(Vector2 position)
        {
            rb.simulated = true;
            box.enabled = true;
            rb.position = position;
            transform.position = position;
            Velocity = Vector2.zero;
            jumpsUsed = 0;
            lastPressedTime = -10f;
            lastGroundedTime = -10f;
            bodyRenderer.color = BodyColor;
            glowRenderer.color = GlowColor;
            Alive = true;
        }

        void Update()
        {
            var game = FenerGame.I;
            if (Alive && game.State == GameState.Playing)
            {
                // Oyunu başlatan dokunuş zıplatmasın
                if (FenerInput.Pressed() && Time.time - game.RunStartTime > 0.1f) lastPressedTime = Time.time;

                // Parmak erken kalkarsa zıplama kısalır
                if (canCutJump && !FenerInput.Held() && Velocity.y > 0f)
                {
                    Velocity = new Vector2(Velocity.x, Velocity.y * jumpCut);
                    canCutJump = false;
                }
            }

            UpdateLooks();
        }

        void FixedUpdate()
        {
            if (!Alive) return;
            var game = FenerGame.I;

            bool grounded = IsGrounded();
            if (grounded && Velocity.y <= 0.01f)
            {
                jumpsUsed = 0;
                lastGroundedTime = Time.time;
            }

            var v = Velocity;
            v.x = game.Speed;
            Velocity = v;

            if (Time.time - lastPressedTime <= jumpBuffer) TryJump();

            if (transform.position.y < -7f) Die();
        }

        void TryJump()
        {
            bool onGround = jumpsUsed == 0 && Time.time - lastGroundedTime <= coyoteTime;
            if (!onGround)
            {
                // Kenardan düşüp zıplamadıysa ilk zıplama hakkı yanmış sayılır, çift zıplama kalır.
                if (jumpsUsed == 0) jumpsUsed = 1;
                if (jumpsUsed >= maxJumps) return;
            }

            Velocity = new Vector2(Velocity.x, jumpVelocity * (jumpsUsed == 0 ? 1f : 0.9f));
            jumpsUsed++;
            lastPressedTime = -10f;
            lastGroundedTime = -10f;
            canCutJump = true;
            FenerGame.I.PlayJump(jumpsUsed > 1);
        }

        bool IsGrounded()
        {
            Vector2 feet = (Vector2)transform.position + new Vector2(0f, -0.42f);
            groundHits.Clear();
            Physics2D.OverlapBox(feet, new Vector2(0.6f, 0.1f), 0f, solidOnly, groundHits);
            foreach (var hit in groundHits)
                if (hit != box) return true;
            return false;
        }

        void UpdateLooks()
        {
            // Hıza göre esneme, parıltının titremesi
            float vy = Alive ? Velocity.y : 0f;
            float stretch = Mathf.Clamp(vy * 0.015f, -0.15f, 0.15f);
            body.localScale = new Vector3(0.85f * (1f - stretch), 0.85f * (1f + stretch), 1f);

            float flicker = 1f + Mathf.Sin(Time.time * 9f) * 0.05f + Mathf.Sin(Time.time * 23f) * 0.03f;
            glowRenderer.transform.localScale = Vector3.one * 3.2f * flicker;
        }

        void OnTriggerEnter2D(Collider2D other)
        {
            if (!Alive) return;
            var coin = other.GetComponent<Coin>();
            if (coin != null) { coin.Collect(); return; }
            if (other.GetComponent<Hazard>() != null) Die();
        }

        void OnCollisionEnter2D(Collision2D collision)
        {
            if (!Alive) return;
            // Bir duvara yandan çarptıysa söner
            for (int i = 0; i < collision.contactCount; i++)
            {
                if (Mathf.Abs(collision.GetContact(i).normal.x) > 0.7f)
                {
                    Die();
                    return;
                }
            }
        }

        public void Die()
        {
            if (!Alive) return;
            Alive = false;
            box.enabled = false;
            Velocity = new Vector2(0f, 9f); // küçük bir sıçrayış, sonra ekrandan düşer
            bodyRenderer.color = new Color(0.45f, 0.45f, 0.5f);
            glowRenderer.color = new Color(0.4f, 0.4f, 0.5f, 0.1f);
            FenerGame.I.OnPlayerDied();
        }
    }
}
