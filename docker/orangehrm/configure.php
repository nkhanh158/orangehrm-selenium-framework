<?php
// Runs once, right after installation: sends email to the mail catcher and adds the baseline data.

$db = new PDO(
    'mysql:host=' . getenv('DB_HOST') . ';dbname=' . getenv('DB_NAME') . ';charset=utf8mb4',
    'root',
    getenv('DB_ROOT_PASSWORD'),
    [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]
);

echo 'Sending email through ' . getenv('SMTP_HOST') . ':' . getenv('SMTP_PORT') . "\n";
$db->exec('DELETE FROM ohrm_email_configuration');
$db->prepare("INSERT INTO ohrm_email_configuration
        (mail_type, sent_as, smtp_host, smtp_port, smtp_auth_type, smtp_security_type)
        VALUES ('smtp', ?, ?, ?, 'none', 'none')")
    ->execute([getenv('MAIL_SENT_AS'), getenv('SMTP_HOST'), (int) getenv('SMTP_PORT')]);

echo "Adding baseline data\n";
$statements = $db->query(file_get_contents(__DIR__ . '/seed.sql'));
// Steps through the result of each statement, so that an error in any of them is thrown, not only in the first.
while ($statements->nextRowset()) {
}
echo "Configuration done\n";
