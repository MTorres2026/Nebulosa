name: Compilar APK

# Compila el APK a petición (Actions → Compilar APK → Run workflow) y lo deja
# como artefacto descargable y en la etiqueta `apk-vNN`.
on:
  push:
    branches: [ arena/203e4db6-nebulosa ]
    # Un commit que solo toca documentación no compila nada.
    paths-ignore:
      - '**.md'
  workflow_dispatch:

permissions:
  contents: write

env:
  APK_NAME: Nebulosa-v171-gps-sin-cortina-dracula-izq.apk
  RELEASE_TAG: v171

jobs:
  apk:
    runs-on: ubuntu-latest
    steps:
      - name: Descargar código
        uses: actions/checkout@v4

      - name: JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      # Firma ESTABLE: el keystore se guarda una vez en la etiqueta git
      # `nebulosa-signing` y se reutiliza en cada compilación, así los APK se
      # instalan encima del anterior sin desinstalar (la caché de Actions no
      # funciona en este repo: devuelve 400). Sustitúyelo por tu keystore
      # cuando quieras firmar con el tuyo.
      - name: Preparar firma estable
        run: |
          set -e
          git config user.name "nebulosa-ci"
          git config user.email "ci@nebulosa.local"
          git fetch -q --depth=1 origin refs/tags/nebulosa-signing:refs/tags/nebulosa-signing || true
          mkdir -p app/keystore
          if git cat-file -e nebulosa-signing:nebulosa-signing.jks 2>/dev/null; then
            git show nebulosa-signing:nebulosa-signing.jks > app/keystore/nebulosa.jks
            echo "Usando keystore existente de la etiqueta nebulosa-signing"
          else
            keytool -genkeypair -keystore app/keystore/nebulosa.jks -storetype PKCS12 \
              -alias nebulosa -keyalg RSA -keysize 2048 -validity 10950 \
              -storepass nebulosa2026 -keypass nebulosa2026 \
              -dname "CN=Nebulosa, O=Nebulosa, C=ES"
            cp app/keystore/nebulosa.jks nebulosa-signing.jks
            git add -f nebulosa-signing.jks
            git commit -qm "keystore de firma estable de Nebulosa" || true
            git tag -f nebulosa-signing
            git push -f origin refs/tags/nebulosa-signing
            echo "Keystore generado y guardado en la etiqueta nebulosa-signing"
          fi
          printf 'storeFile=keystore/nebulosa.jks\nstorePassword=nebulosa2026\nkeyAlias=nebulosa\nkeyPassword=nebulosa2026\n' > keystore.properties
          cat keystore.properties

      # Gradle: se usa el que trae el runner y, si no lo hay, se descarga.
      # (La acción setup-gradle dependía del servicio de caché de Actions, que
      # en este repositorio devuelve 400 y hacía fallar el paso sin compilar.)
      - name: Gradle 8.7
        run: |
          set -o pipefail
          {
            set -x
            if command -v gradle >/dev/null 2>&1; then
              echo "gradle del runner:"
              gradle --version
            else
              curl -sSL --retry 3 -o /tmp/gradle.zip https://services.gradle.org/distributions/gradle-8.7-bin.zip
              file /tmp/gradle.zip || true
              unzip -q -o /tmp/gradle.zip -d "$HOME/gradle-dist"
              echo "$HOME/gradle-dist/gradle-8.7/bin" >> "$GITHUB_PATH"
              "$HOME/gradle-dist/gradle-8.7/bin/gradle" --version
            fi
          } 2>&1 | tee /tmp/build.log

      - name: Compilar APK firmado
        run: |
          set -o pipefail
          gradle :app:assembleRelease --no-daemon --stacktrace 2>&1 | tee /tmp/build.log

      # Si la compilación falla, el registro se guarda en la etiqueta git
      # `log-vNN`: es la única forma de leerlo desde el entorno de trabajo
      # (la descarga de logs de Actions está bloqueada).
      - name: Publicar registro si falla
        if: failure()
        run: |
          git config user.name "nebulosa-ci"
          git config user.email "ci@nebulosa.local"
          git checkout --orphan registro-build || true
          git rm -rf --cached . >/dev/null 2>&1 || true
          cp /tmp/build.log ./build.log 2>/dev/null || echo "sin log" > build.log
          echo "== espacio en disco ==" >> build.log
          df -h >> build.log 2>&1 || true
          git add -f build.log
          git commit -qm "registro de compilacion fallida" || true
          git tag -f "log-$RELEASE_TAG"
          git push -f origin "refs/tags/log-$RELEASE_TAG" || true

      - name: Preparar artefacto
        run: |
          mkdir -p out
          cp app/build/outputs/apk/release/app-release.apk "out/${{ env.APK_NAME }}"
          ls -l out

      - name: Subir APK
        uses: actions/upload-artifact@v4
        with:
          name: nebulosa-apk
          path: out/${{ env.APK_NAME }}
          if-no-files-found: error

      # Release de GitHub con el APK adjunto: es el enlace de descarga directo
      # (https://github.com/<repo>/releases/download/vNN/<apk>) equivalente a
      # las releases v85/v86. La subida de adjuntos solo puede hacerse desde el
      # propio runner, no desde el entorno de trabajo.
      - name: Publicar release con el APK
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          NOTAS="Arreglos de la pantalla de Musica: la tarjeta del reproductor se salia por abajo (no se veian barra, tiempos ni botones) y el boton + Elegir no aparecia cuando no habia ninguna sesion de musica. Ademas la barra de progreso del sistema se cambiaba de tamaño y salia como una barra vertical suelta; ahora se dibuja a mano."
          NOTAS="$NOTAS
          versionCode 171 · versionName 3.7.90-musica-arreglos · minSdk 24 · target 34. Firma estable: se instala encima de la v150 sin desinstalar."
          gh release view "$RELEASE_TAG" >/dev/null 2>&1 || gh release create "$RELEASE_TAG" \
            --target "$GITHUB_SHA" \
            --title "Nebulosa $RELEASE_TAG · 3.7.90-musica-arreglos" \
            --notes "$NOTAS"
          gh release upload "$RELEASE_TAG" "out/${{ env.APK_NAME }}" --clobber

      # Además se publica como etiqueta git: así el APK se puede traer por git
      # (mismo canal que el código) sin tocar ramas.
      - name: Publicar APK en la etiqueta apk-vNN
        run: |
          git config user.name "nebulosa-ci"
          git config user.email "ci@nebulosa.local"
          cp "out/${{ env.APK_NAME }}" "./$APK_NAME"
          git add -f "$APK_NAME"
          git commit -qm "APK v171 (artefacto de compilacion)"
          git tag -f "apk-$RELEASE_TAG"
          git push -f origin "refs/tags/apk-$RELEASE_TAG"
