using UnityEngine;

namespace Fener
{
    // Toplanabilir kıvılcım. Her biri 10 puan.
    public class Coin : MonoBehaviour
    {
        Vector3 basePosition;
        float seed;
        bool collected;

        void Start()
        {
            basePosition = transform.localPosition;
            seed = Random.value * 10f;
        }

        void Update()
        {
            float t = Time.time * 3f + seed;
            transform.localPosition = basePosition + new Vector3(0f, Mathf.Sin(t) * 0.08f, 0f);
        }

        public void Collect()
        {
            if (collected) return;
            collected = true;
            FenerGame.I.OnCoin();
            Destroy(gameObject);
        }
    }
}
