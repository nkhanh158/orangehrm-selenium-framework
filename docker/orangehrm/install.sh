#!/bin/sh
# Installs OrangeHRM on first start, then starts Apache. The installation is skipped when the configuration file
# from an earlier start is still in the confs volume.
set -eu

APP_DIR=/var/www/html
CONF_FILE="$APP_DIR/lib/confs/Conf.php"

if [ ! -f "$CONF_FILE" ]; then
    echo "Installing OrangeHRM for $ORANGEHRM_BASE_URL"
    # Read by cli_install.php, which deletes it afterwards because it holds database credentials.
    cat > "$APP_DIR/installer/cli_install_config.yaml" <<EOF
database:
  hostName: $DB_HOST
  hostPort: 3306
  databaseName: $DB_NAME
  privilegedDatabaseUser: root
  privilegedDatabasePassword: "$DB_ROOT_PASSWORD"
  useSameDbUserForOrangeHRM: n
  orangehrmDatabaseUser: $DB_USER
  orangehrmDatabasePassword: "$DB_PASSWORD"
  isExistingDatabase: n
  enableDataEncryption: n
organization:
  name: "$ORGANIZATION_NAME"
  country: US
instance:
  baseUrl: $ORANGEHRM_BASE_URL
admin:
  adminUserName: "$ADMIN_USERNAME"
  adminPassword: "$ADMIN_PASSWORD"
  adminEmployeeFirstName: Local
  adminEmployeeLastName: Admin
  workEmail: admin@orangehrm.local
  contactNumber: ~
  registrationConsent: false
license:
  agree: y
EOF
    php "$APP_DIR/installer/cli_install.php"
    chown -R www-data:www-data "$APP_DIR/lib/confs"
    php "$(dirname "$0")/configure.php"
fi

exec docker-php-entrypoint apache2-foreground
