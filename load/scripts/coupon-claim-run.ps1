#     1 :        k6(step3b)      
# : .\coupon-claim-run.ps1 -Label pilot-A-10 -Requests 10 -Stock 1000 -SameUser 0 -TokenOffset 0 -LockScope COUPON
param(
  [Parameter(Mandatory)] [string]$Label,
  [Parameter(Mandatory)] [int]$Requests,
  [int]$Stock = 1000,
  [int]$SameUser = 0,
  [int]$TokenOffset = 0,
  [string]$LockScope = "COUPON",
  [string]$StockOrder = "STOCK_FIRST"
)

$ErrorActionPreference = "Stop"
$key = "$HOME\.ssh\google_compute_engine"
$appKey = "$HOME\.ssh\livepick_perf_deploy"
$dbIp = "34.158.199.177"
$appIp = "34.50.59.117"
$k6Ip = "34.158.211.15"
$outDir = Join-Path $PSScriptRoot "..\results\coupon-claim\$Label"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

function Invoke-Remote([string]$ip, [string]$sshKey, [string]$script) {
  $prev = $ErrorActionPreference; $ErrorActionPreference = "Continue"; $out = ($script -replace "`r", "") | ssh -i $sshKey -o StrictHostKeyChecking=accept-new -o LogLevel=ERROR "yujin09219@$ip" "bash -s" 2>&1 | Out-String; $ErrorActionPreference = $prev; return $out
}

function Fill([string]$template, [hashtable]$values) {
  $out = $template
  foreach ($k in $values.Keys) { $out = $out.Replace($k, [string]$values[$k]) }
  return $out
}

# 1)    ( Stock, 1 1)
$createSqlTpl = @'
INSERT INTO coupon (coupon_uuid, coupon_name, discount_type, discount_amount, minimum_order_amount, created_at, updated_at)
VALUES (UUID(), 'LABEL', 'FIXED', 1000, 0, NOW(6), NOW(6));
SET @cid = LAST_INSERT_ID();
INSERT INTO shop_coupon (is_active, coupon_id, coupon_type, created_at, updated_at, end_at, start_at, issued_quantity, per_user_limit, shop_coupon_uuid, shop_id, status, total_quantity)
VALUES (1, @cid, 'GENERAL', NOW(6), NOW(6), '2027-12-31 00:00:00', '2026-01-01 00:00:00', 0, 1, UUID(), 'a1000000-0000-4000-8000-000000000001', 'ISSUING', STOCK);
SELECT shop_coupon_uuid FROM shop_coupon WHERE shop_coupon_id = LAST_INSERT_ID();
'@
$createSql = Fill $createSqlTpl @{ 'LABEL' = $Label; 'STOCK' = "$Stock" }
$createScriptTpl = @'
P=$(sudo grep ^MYSQL_ROOT_PASSWORD= /opt/livepick/db/.env | cut -d= -f2-)
cat > /tmp/create-coupon.sql <<'SQL'
__SQL__
SQL
sudo docker exec -i lp-mysql sh -c "mysql -uroot -p'$P' coupon_db -N" < /tmp/create-coupon.sql 2>&1 | grep -v Warning
rm -f /tmp/create-coupon.sql
'@
$createScript = Fill $createScriptTpl @{ '__SQL__' = $createSql }
$shopCouponUuid = ((Invoke-Remote $dbIp $key $createScript).Trim() -split "`n" | Select-Object -Last 1).Trim()
if ($shopCouponUuid -notmatch '^[0-9a-f-]{36}$') { throw "  : $shopCouponUuid" }
$meta = "shop_coupon_uuid=$shopCouponUuid`nlock_scope=$LockScope stock_order=$StockOrder requests=$Requests stock=$Stock same_user=$SameUser token_offset=$TokenOffset`n"
Set-Content -Path "$outDir\meta.txt" -Value $meta -Encoding utf8

# 2)       
$scopeTpl = @'
cd /opt/livepick/app
if grep -q COUPON_CLAIM_LOCK_SCOPE docker-compose.coupon.yml; then
  sudo sed -i -E "s|COUPON_CLAIM_LOCK_SCOPE: .*|COUPON_CLAIM_LOCK_SCOPE: __SCOPE__|" docker-compose.coupon.yml
else
  sudo sed -i "/SPRING_PROFILES_ACTIVE: prod/a\      COUPON_CLAIM_LOCK_SCOPE: __SCOPE__" docker-compose.coupon.yml
fi
if grep -q COUPON_CLAIM_STOCK_UPDATE_ORDER docker-compose.coupon.yml; then
  sudo sed -i -E "s|COUPON_CLAIM_STOCK_UPDATE_ORDER: .*|COUPON_CLAIM_STOCK_UPDATE_ORDER: __ORDER__|" docker-compose.coupon.yml
else
  sudo sed -i "/SPRING_PROFILES_ACTIVE: prod/a\      COUPON_CLAIM_STOCK_UPDATE_ORDER: __ORDER__" docker-compose.coupon.yml
fi
F="-f docker-compose.gw.yml -f docker-compose.auth.yml -f docker-compose.live.yml -f docker-compose.coupon.yml -f docker-compose.shop.yml -f docker-compose.product.yml -f docker-compose.utility.yml --env-file .env"
sudo docker compose $F up -d --no-deps --force-recreate coupon-service >/dev/null 2>&1
for i in $(seq 1 40); do c=$(curl -s -m 3 -o /dev/null -w '%{http_code}' http://127.0.0.1:8102/actuator/health); [ "$c" = "200" ] && break; sleep 3; done
sleep 30; echo "coupon health=$c scope=$(sudo docker exec app-coupon-service printenv COUPON_CLAIM_LOCK_SCOPE)"
'@
Invoke-Remote $appIp $appKey (Fill $scopeTpl @{ '__SCOPE__' = $LockScope; '__ORDER__' = $StockOrder }) | Out-File "$outDir\scope.txt" -Encoding utf8

# 3a) snapshot before k6: InnoDB row-lock counters and coupon-service Hikari pool metrics
$snapSqlTpl = @'
SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_row_lock_waits','Innodb_row_lock_time','Innodb_row_lock_current_waits');
'@
$snapDbTpl = @'
P=$(sudo grep ^MYSQL_ROOT_PASSWORD= /opt/livepick/db/.env | cut -d= -f2-)
cat > /tmp/snap.sql <<'SQL'
__SQL__
SQL
sudo docker exec -i lp-mysql sh -c "mysql -uroot -p'$P' -N" < /tmp/snap.sql 2>&1 | grep -v Warning
rm -f /tmp/snap.sql
'@
$hikariCmd = "curl -s -m 10 http://127.0.0.1:8102/actuator/prometheus | grep -E '^hikaricp_connections'"
function Take-Snapshot([string]$suffix) {
  $snapDb = Fill $snapDbTpl @{ '__SQL__' = $snapSqlTpl }
  Invoke-Remote $dbIp $key $snapDb | Out-File "$outDir\db-status-$suffix.txt" -Encoding utf8
  ssh -i $appKey -o LogLevel=ERROR "yujin09219@$appIp" $hikariCmd 2>$null | Out-File "$outDir\hikari-$suffix.txt" -Encoding utf8
}
Take-Snapshot "before"

# 3) k6  (step3b, k6 VM)
$k6Tpl = @'
cd ~/load/scripts
T=$(head -n1 ~/load/tokens/tokens.csv | cut -d, -f2)
for i in $(seq 1 40); do b=$(curl -s -m 5 -X POST -H "Authorization: Bearer $T" http://10.178.0.3:8080/api/v1/shop-coupons/00000000-0000-0000-0000-000000000000/claims); echo "$b" | grep -q COUPON4041 && break; sleep 2; done
SHOP_COUPON_ID=__SCC__ BASE_URL=http://10.178.0.3:8080 VUS=__N__ REQUEST_COUNT=__N__ SAME_USER=__SAME__ TOKEN_OFFSET=__OFF__ TOKEN_FILE=../tokens/tokens.csv MAX_DURATION=5m \
  k6 run --quiet --no-color --summary-export ~/load/runs/coupon-__LABEL__.json --out json=~/load/runs/raw-__LABEL__.json step3b-general-coupon.js > ~/load/runs/coupon-__LABEL__.log 2>&1
echo "k6 exit=$?"
grep -E 'general_coupon_(created|ok_no_create|http_failed|network_failed)|general_coupon_claim_ms' ~/load/runs/coupon-__LABEL__.log | head -n 20
'@
$k6Script = Fill $k6Tpl @{ '__SCC__' = $shopCouponUuid; '__N__' = "$Requests"; '__SAME__' = "$SameUser"; '__OFF__' = "$TokenOffset"; '__LABEL__' = $Label }
Invoke-Remote $k6Ip $key $k6Script | Out-File "$outDir\k6.txt" -Encoding utf8

Take-Snapshot "after"

# 4)   (  Prometheus )
ssh -i $appKey -o LogLevel=ERROR "yujin09219@$appIp" "curl -s -m 10 http://127.0.0.1:8102/actuator/prometheus | grep -E '^coupon_claim'" 2>$null | Out-File "$outDir\prometheus.txt" -Encoding utf8

# 5)  
$checkSqlTpl = @'
SELECT total_quantity, issued_quantity, (issued_quantity <= total_quantity) AS within_stock
FROM shop_coupon WHERE shop_coupon_uuid = 'SCC';
SELECT COUNT(*) AS user_coupon_rows, COUNT(DISTINCT user_id) AS distinct_users, MAX(cnt) AS max_per_user
FROM (SELECT user_id, COUNT(*) AS cnt FROM user_coupon
      WHERE shop_coupon_id = (SELECT shop_coupon_id FROM shop_coupon WHERE shop_coupon_uuid = 'SCC')
      GROUP BY user_id) t;
'@
$checkScriptTpl = @'
P=$(sudo grep ^MYSQL_ROOT_PASSWORD= /opt/livepick/db/.env | cut -d= -f2-)
cat > /tmp/check-coupon.sql <<'SQL'
__SQL__
SQL
sudo docker exec -i lp-mysql sh -c "mysql -uroot -p'$P' coupon_db" < /tmp/check-coupon.sql 2>&1 | grep -v Warning
rm -f /tmp/check-coupon.sql
'@
$checkScript = Fill $checkScriptTpl @{ '__SQL__' = (Fill $checkSqlTpl @{ 'SCC' = $shopCouponUuid }) }
Invoke-Remote $dbIp $key $checkScript | Out-File "$outDir\integrity.txt" -Encoding utf8

$ErrorActionPreference = "Continue"
$g = "$env:LOCALAPPDATA\Google\Cloud SDK\google-cloud-sdk\bin\gcloud.cmd"; & $g compute scp "livepick-k6:load/runs/coupon-$Label.json" $outDir --project project-98e49d44-acba-47e8-954 --zone asia-northeast3-a --quiet 2>$null | Out-Null
& $g compute scp "livepick-k6:load/runs/coupon-$Label.log" $outDir --project project-98e49d44-acba-47e8-954 --zone asia-northeast3-a --quiet 2>$null | Out-Null
Write-Host "== k6"; Get-Content "$outDir\k6.txt"
Write-Host "== integrity"; Get-Content "$outDir\integrity.txt"
Write-Host "== scope"; Get-Content "$outDir\scope.txt"








