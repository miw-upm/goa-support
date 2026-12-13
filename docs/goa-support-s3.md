# Amazon S3 para goa-support

## Staging

### 1. Crear el bucket

En [S3 en Irlanda](https://console.aws.amazon.com/s3/buckets?region=eu-west-1), pulsa **Crear bucket**.

- **Región** — Europa (Irlanda), `eu-west-1`
- **Tipo** — Uso general
- **Espacio de nombres del bucket** — Espacio de nombres global
- **Nombre** — `goa-documents-staging` `goa-documents-main`
- **Propiedad de los objetos** — ACL deshabilitadas
- **Acceso público** — Bloquear todo
- **Control de versiones** — Habilitado
- **Cifrado** — SSE-S3, con claves administradas por Amazon S3
- **Clave de bucket** — Desactivada si aparece la opción

Pulsa **Crear bucket**. Si el nombre está ocupado, usa el nuevo nombre en la política IAM y en la configuración de staging.

#### Eliminar versiones no actuales a los 30 días

> **El borrado es irreversible.** La regla afecta a todo el bucket, incluidas las versiones de documentos sobrescritos que ya cumplan el plazo.

1. Confirma que estás en el bucket de producción y que el control de versiones está habilitado.
2. En **Administración → Crear regla de ciclo de vida**, escribe `clientes-borrados-30-dias`.
3. Selecciona **Aplicar a todos los objetos del bucket**.
4. Marca solo **Eliminar permanentemente las versiones no actuales de los objetos**.
5. Indica **30 días** desde que cada versión dejó de ser la actual. Deja vacío el número de versiones que se deben conservar.
6. Pulsa **Crear regla** y comprueba que está habilitada.

### 2. Crear la política IAM

En [IAM](https://console.aws.amazon.com/iam/), abre **Políticas → Crear política → JSON** y pega este código.

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:GetObject",
        "s3:DeleteObject"
      ],
      "Resource": "arn:aws:s3:::goa-documents-staging/*"
    }
  ]
}
```
Equivalente para `main`

Pulsa **Siguiente**, completa los campos y selecciona **Crear política**.

- **Nombre** — `goa-support-documents-staging`
- **Descripción** — Permite a goa-support subir, leer y borrar documentos en goa-documents-staging. El bucket tiene habilitado el control de versiones.

La política permite operar sobre cualquier tipo de archivo. Valida los PDF en la aplicación.

### 3. Crear el usuario y la clave de acceso

1. En **IAM → Usuarios → Crear usuario**, escribe `s3-documents-ocanabogados-staging`.
2. Deja desmarcado el acceso a la consola y pulsa **Siguiente**.
3. Elige **Asociar políticas directamente**, marca solo `goa-support-documents-staging` y pulsa **Siguiente → Crear usuario**.
4. Abre el usuario y entra en **Credenciales de seguridad → Claves de acceso → Crear clave de acceso**.
5. Elige **Aplicación que se ejecuta en un servicio informático de AWS**. Confirma si se solicita y pulsa **Siguiente**.
6. Escribe `goa-support staging en Lightsail` como descripción y pulsa **Crear clave de acceso**.

> Guarda el ID y la clave secreta en el gestor de contraseñas antes de cerrar la pantalla. **AWS solo muestra la clave secreta una vez.**

### 4. Configurar GitHub Actions y Docker

En el repositorio `goa-support`, abre **Settings → Secrets and variables → Actions → New repository secret**. Crea estos dos secretos con los valores de AWS.

- `AWS_S3_ACCESS_KEY_ID_STAGING` — ID de clave de acceso
- `AWS_S3_SECRET_ACCESS_KEY_STAGING` — Clave de acceso secreta

En el despliegue de staging, añade estas líneas a `docker run` antes del nombre de la imagen.

```bash
-e AWS_S3_ACCESS_KEY_ID="${{ secrets.AWS_S3_ACCESS_KEY_ID_STAGING }}" \
-e AWS_S3_SECRET_ACCESS_KEY="${{ secrets.AWS_S3_SECRET_ACCESS_KEY_STAGING }}" \
```




