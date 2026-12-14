# Amazon S3 para goa-support en STAGING y MAIN

## 1. Crear los buckets

En [S3 en Irlanda](https://console.aws.amazon.com/s3/buckets?region=eu-west-1), pulsa **Crear bucket** para cada entorno.

- **STAGING** — `goa-documents-staging`
- **MAIN** — `goa-documents-main`

Elige **Uso general**, espacio de nombres global y región `eu-west-1`. Deshabilita las ACL, bloquea todo el acceso público y habilita el control de versiones. Usa cifrado **SSE-S3** y desactiva la clave de bucket si aparece la opción.

## 2. Crear las políticas IAM

En [IAM](https://console.aws.amazon.com/iam/), abre **Políticas → Crear política → JSON**. Crea `goa-support-documents-staging` con estos permisos.

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": ["s3:PutObject", "s3:GetObject", "s3:DeleteObject"],
      "Resource": "arn:aws:s3:::goa-documents-staging/*"
    }
  ]
}
```

Para MAIN, crea `goa-support-documents-main` con el mismo JSON y cambia `Resource` a `arn:aws:s3:::goa-documents-main/*`.

## 3. Crear los usuarios IAM de S3

En **IAM → Usuarios → Crear usuario**, deja desmarcado el acceso a la consola y asocia directamente solo la política del entorno.

- **STAGING** — `s3-documents-ocanabogados-staging` con `goa-support-documents-staging`.
- **MAIN** — `s3-documents-ocanabogados-main` con `goa-support-documents-main`.

En **Credenciales de seguridad → Crear clave de acceso**, elige **Aplicación que se ejecuta en un servicio informático de AWS**. Guarda el ID y la clave secreta antes de cerrar la pantalla. AWS solo muestra la clave secreta una vez.

## 4. Configurar Parameter Store y GitHub Actions

En [Parameter Store](https://eu-west-1.console.aws.amazon.com/systems-manager/parameters?region=eu-west-1), guarda las credenciales de S3 como parámetros estándar `SecureString` con `alias/aws/ssm`.

- **STAGING** — `/goa/staging/AWS_S3_ACCESS_KEY_ID` y `/goa/staging/AWS_S3_SECRET_ACCESS_KEY`.
- **MAIN** — `/goa/main/AWS_S3_ACCESS_KEY_ID` y `/goa/main/AWS_S3_SECRET_ACCESS_KEY`.

En **GitHub → Settings → Secrets and variables → Actions**, guarda las credenciales IAM de lectura de Parameter Store (SSM).

- **STAGING** — `AWS_SSM_ACCESS_KEY_ID_STAGING` y `AWS_SSM_SECRET_ACCESS_KEY_STAGING`.
- **MAIN** — `AWS_SSM_ACCESS_KEY_ID_MAIN` y `AWS_SSM_SECRET_ACCESS_KEY_MAIN`.

El CD pasa las credenciales SSM al contenedor como `AWS_ACCESS_KEY_ID` y `AWS_SECRET_ACCESS_KEY`. También define `GOA_ENV` (`staging` o `main`). Al arrancar, Spring usa el bucket `goa-documents-${GOA_ENV}` y lee las credenciales de S3 desde `/goa/${GOA_ENV}/`.

## 5. Subir el logo y el sello

Sube las dos imágenes a ambos buckets con estas claves exactas, sin habilitar el acceso público.

- `company-profile/logo.png`
- `company-profile/stamp.png`

En DEV, la aplicación lee las imágenes locales de `src/main/resources/company-profile/`.

## 6. Solo MAIN · Eliminar versiones no actuales a los 30 días

En `goa-documents-main`, abre **Administración → Crear regla de ciclo de vida**.

1. Escribe `clientes-borrados-30-dias` y selecciona **Aplicar a todos los objetos del bucket**.
2. Marca solo **Eliminar permanentemente las versiones no actuales de los objetos**.
3. Indica **30 días** desde que la versión dejó de ser actual. Deja vacío el número de versiones que se deben conservar.
4. Pulsa **Crear regla** y comprueba que está habilitada.

> **El borrado es irreversible.** También afecta a las versiones anteriores del logo y del sello, incluidas las que ya cumplan el plazo.
