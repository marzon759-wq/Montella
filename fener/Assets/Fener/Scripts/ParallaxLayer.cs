using UnityEngine;

namespace Fener
{
    // Arka plan katmanı: kameradan daha yavaş kayar, derinlik hissi verir.
    // factor = 1 ise ekranda sabit durur, 0 ise zeminle aynı hızda kayar.
    public class ParallaxLayer : MonoBehaviour
    {
        public float factor = 0.5f;

        // spawn(katman, x): x konumuna yeni bir parça koyar ve bir sonraki parçaya kadar olan mesafeyi döndürür.
        public System.Func<Transform, float, float> spawn;

        float nextX;
        bool started;

        public void Tick(float cameraX, float halfWidth)
        {
            transform.position = new Vector3(cameraX * factor, transform.position.y, transform.position.z);
            float localCam = cameraX - transform.position.x;

            if (!started)
            {
                nextX = localCam - halfWidth - 4f;
                started = true;
            }

            float right = localCam + halfWidth + 4f;
            while (nextX < right) nextX += Mathf.Max(0.1f, spawn(transform, nextX));

            float left = localCam - halfWidth - 8f;
            for (int i = transform.childCount - 1; i >= 0; i--)
            {
                var child = transform.GetChild(i);
                if (child.localPosition.x < left) Destroy(child.gameObject);
            }
        }

        public void Clear()
        {
            for (int i = transform.childCount - 1; i >= 0; i--) Destroy(transform.GetChild(i).gameObject);
            started = false;
        }
    }
}
