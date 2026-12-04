using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace Fener.EditorTools
{
    // Unity'nin üst menüsüne "Fener" menüsü ekler.
    public static class FenerSetup
    {
        const string ScenePath = "Assets/Scenes/Fener.unity";

        [MenuItem("Fener/1 - Oyunu Sahneye Ekle")]
        static void AddToScene()
        {
            if (Object.FindFirstObjectByType<FenerGame>() == null)
            {
                var go = new GameObject("Fener Oyun");
                go.AddComponent<FenerGame>();
                Undo.RegisterCreatedObjectUndo(go, "Fener Oyun");
            }

            var scene = EditorSceneManager.GetActiveScene();
            string path = scene.path;
            if (string.IsNullOrEmpty(path))
            {
                Directory.CreateDirectory("Assets/Scenes");
                path = ScenePath;
            }
            EditorSceneManager.SaveScene(scene, path);
            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(path, true) };

            EditorUtility.DisplayDialog("Fener",
                "Oyun sahneye eklendi ve kaydedildi.\n\nŞimdi üstteki ▶ (Play) düğmesine bas.\nBilgisayarda Boşluk tuşu veya fare tıklaması = zıplama.",
                "Tamam");
        }

        [MenuItem("Fener/2 - Android Ayarlarını Yap")]
        static void SetupAndroid()
        {
            PlayerSettings.productName = "Fener";
            PlayerSettings.SetApplicationIdentifier(NamedBuildTarget.Android, "com.montella.fener");
            PlayerSettings.SetScriptingBackend(NamedBuildTarget.Android, ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64 | AndroidArchitecture.ARMv7;

            PlayerSettings.defaultInterfaceOrientation = UIOrientation.AutoRotation;
            PlayerSettings.allowedAutorotateToPortrait = false;
            PlayerSettings.allowedAutorotateToPortraitUpsideDown = false;
            PlayerSettings.allowedAutorotateToLandscapeLeft = true;
            PlayerSettings.allowedAutorotateToLandscapeRight = true;

            bool switched = EditorUserBuildSettings.SwitchActiveBuildTarget(BuildTargetGroup.Android, BuildTarget.Android);
            if (switched)
            {
                EditorUtility.DisplayDialog("Fener",
                    "Android ayarları hazır.\n\nTelefonu USB ile bağla ve File > Build Profiles > Build And Run'a bas.\n(Telefonda Geliştirici Seçenekleri ve USB Hata Ayıklama açık olmalı.)",
                    "Tamam");
            }
            else
            {
                EditorUtility.DisplayDialog("Fener",
                    "Ayarlar yapıldı ama Android'e geçilemedi.\n\nAndroid modülü yüklü değil olabilir:\nUnity Hub > Installs > Unity sürümünün yanındaki dişli > Add modules > Android Build Support (alt seçenekleriyle birlikte) işaretle ve kur.",
                    "Tamam");
            }
        }
    }
}
