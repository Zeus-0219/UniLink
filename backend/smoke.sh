#!/usr/bin/env bash
# UniLink 后端冒烟测试（对应需求书验收标准 AC01~AC10 的核心链路）
# 前置：后端已在 http://localhost:8080 运行，测试数据已初始化（密码均为 123456）
BASE=http://localhost:8080/api
PASS=0; FAIL=0

ok()   { PASS=$((PASS+1)); echo "PASS: $1"; }
bad()  { FAIL=$((FAIL+1)); echo "FAIL: $1"; }

json() { python -c "import sys,json;d=json.load(sys.stdin);print(eval(sys.argv[1]))" "$1" 2>/dev/null; }

login() {
  curl -s -X POST $BASE/auth/login -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"123456\"}" | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])"
}

echo "===== AC01 注册 / 登录 ====="
T_STU1=$(login stu1)
T_STU5=$(login stu5)
T_ORG1=$(login org1)
T_ADMIN=$(login admin)
[ ${#T_STU1} -gt 20 ] && ok "登录成功（stu1）" || bad "登录失败"

R=$(curl -s -X POST $BASE/auth/register -H 'Content-Type: application/json' -d '{"username":"stu1","password":"123456","nickname":"x"}')
echo "$R" | grep -q "已被注册" && ok "AC01 重复账号被拒绝" || bad "AC01 重复注册未拦截：$R"

echo "===== AC02/AC03/AC10 活动浏览与报名 ====="
R=$(curl -s "$BASE/activities?keyword=Python" -H "Authorization: Bearer $T_STU1")
echo "$R" | grep -q "数据分析训练营" && ok "AC02 学生可搜索查看活动" || bad "AC02 活动搜索失败"
ACT2_ID=$(echo "$R" | python -c "import sys,json;print(json.load(sys.stdin)['data'][0]['id'])")

R=$(curl -s -X POST $BASE/activities/$ACT2_ID/register -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' -d '{"type":"INDIVIDUAL"}')
echo "$R" | grep -q '"status":"PENDING"' && ok "AC03 个人报名成功（待审核）" || bad "AC03 报名失败：$R"
R=$(curl -s -X POST $BASE/activities/$ACT2_ID/register -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' -d '{"type":"INDIVIDUAL"}')
echo "$R" | grep -q "请勿重复提交" && ok "AC03 重复报名被拦截" || bad "AC03 重复报名未拦截：$R"

echo "===== 组织者审核 ====="
REG_ID=$(curl -s "$BASE/activities/$ACT2_ID/registrations" -H "Authorization: Bearer $T_ORG1" | python -c "import sys,json;print(json.load(sys.stdin)['data'][0]['id'])")
R=$(curl -s -X POST $BASE/registrations/$REG_ID/review -H "Authorization: Bearer $T_ORG1" -H 'Content-Type: application/json' -d '{"action":"approve"}')
echo "$R" | grep -q "APPROVED" && ok "报名审核通过" || bad "报名审核失败：$R"

echo "===== AC08 权限控制 ====="
R=$(curl -s -X POST $BASE/registrations/$REG_ID/review -H "Authorization: Bearer $T_STU5" -H 'Content-Type: application/json' -d '{"action":"reject"}')
echo "$R" | grep -q "无权管理该活动" && ok "AC08 非组织者无法审核他人活动" || bad "AC08 权限校验缺失：$R"
R=$(curl -s "$BASE/admin/stats" -H "Authorization: Bearer $T_STU1")
echo "$R" | grep -q "权限不足" && ok "AC08 普通用户无法访问管理员接口" || bad "AC08 管理员接口越权：$R"
R=$(curl -s "$BASE/admin/stats" -H "Authorization: Bearer $T_ADMIN")
echo "$R" | grep -q "userCount" && ok "管理员可查看平台统计" || bad "管理员统计失败：$R"

echo "===== AC09 二维码签到 ====="
QR=$(curl -s -X POST $BASE/activities/$ACT2_ID/checkin-token -H "Authorization: Bearer $T_ORG1")
QR_TOKEN=$(echo "$QR" | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
[ ${#QR_TOKEN} -ge 16 ] && ok "组织者生成签到二维码" || bad "二维码生成失败：$QR"
R=$(curl -s -X POST $BASE/checkin -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' -d "{\"token\":\"$QR_TOKEN\"}")
echo "$R" | grep -q "checkinAt" && ok "AC09 有资格学生签到成功" || bad "AC09 签到失败：$R"
R=$(curl -s -X POST $BASE/checkin -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' -d "{\"token\":\"$QR_TOKEN\"}")
echo "$R" | grep -q "请勿重复签到" && ok "AC09 重复签到被拦截" || bad "AC09 重复签到未拦截：$R"
R=$(curl -s -X POST $BASE/checkin -H "Authorization: Bearer $T_STU5" -H 'Content-Type: application/json' -d "{\"token\":\"$QR_TOKEN\"}")
echo "$R" | grep -q "签到资格" && ok "AC09 无报名资格被拒绝" || bad "AC09 资格校验缺失：$R"

echo "===== AC05/06/07 团队 / 招募 / 匹配 ====="
TEAM1_ID=$(curl -s "$BASE/teams" -H "Authorization: Bearer $T_STU1" | python -c "import sys,json;print(json.load(sys.stdin)['data'][0]['id'])")
R=$(curl -s "$BASE/teams/$TEAM1_ID/match" -H "Authorization: Bearer $T_STU1")
echo "$R" | grep -q "推荐原因\|reasons" && ok "AC07 匹配推荐返回候选人与依据" || bad "AC07 匹配失败：$R"
echo "$R" | python -c "
import sys,json
d=json.load(sys.stdin)['data']
top=d[0]
print('  匹配TOP1:', top['nickname'], '分数', top['score'], '原因', top['reasons'])"

R=$(curl -s -X POST $BASE/teams/$TEAM1_ID/apply -H "Authorization: Bearer $T_STU5" -H 'Content-Type: application/json' -d '{"message":"我会Vue和JS"}')
echo "$R" | grep -q "PENDING" && ok "AC05 学生提交加入申请" || bad "申请失败：$R"

APP_ID=$(curl -s "$BASE/teams/$TEAM1_ID/applications" -H "Authorization: Bearer $T_STU1" | python -c "import sys,json;print(json.load(sys.stdin)['data'][0]['id'])")
R=$(curl -s -X POST $BASE/applications/$APP_ID/review -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' -d '{"action":"approve"}')
echo "$R" | grep -q "APPROVED" && ok "AC06 负责人通过申请（成员入队）" || bad "申请审批失败：$R"

echo "===== AI 活动简介生成权限 ====="
CODE=$(curl -s -o /dev/null -w "%{http_code}" -X POST $BASE/ai/activity-description \
  -H "Authorization: Bearer $T_STU1" -H 'Content-Type: application/json' \
  -d '{"title":"校园活动","type":"实践"}')
[ "$CODE" = "403" ] && ok "学生不能调用组织者的 AI 简介生成接口" || bad "AI 接口权限校验异常：HTTP $CODE"

echo ""
echo "======================================"
echo "冒烟测试结果: PASS=$PASS FAIL=$FAIL"
echo "======================================"
