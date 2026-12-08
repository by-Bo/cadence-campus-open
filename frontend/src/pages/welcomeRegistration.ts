type RegistrationIntent = 'open' | 'clarify' | 'decline' | 'staff' | 'trouble' | 'other'

const registrationRequest = /注册|(?:创建|新建|开通|生成|申请).{0,18}(?:账号|账户|帐号)|开(?:一?个)?号/
const staffAccount = /(?:管理员|管理端|教师|老师|辅导员|教务|后勤|运维)(?:的|用的)?(?:账号|账户|帐号|身份)|(?:注册|创建|开通|申请|新建)(?:一个|个)?(?:教师|老师|管理员|辅导员|教务|后勤|运维)|我是(?:一名)?(?:教师|老师|辅导员)|提升权限/
const accountRecovery = /找回|忘记.{0,4}密码|修改密码|重置密码|删(?:除|掉)(?:账号|账户|帐号)/
const registrationTrouble = /注册.{0,6}(?:失败|不了|不上|不成功)|(?:无法|不能|没法)注册|(?:用户名|账号).{0,6}(?:已存在|被占用)/
const registrationDecline = /(?:不(?:想|要|用|准备|打算|需要)|无需|不必|别|暂不|先不).{0,12}(?:注册|创建|开通|申请|开(?:一?个)?号)/
const registrationQuestion = /(?:注册|开通)(?:账号|帐号|账户)?(?:后|流程|条件|有什么|需要|会不会)/

export function welcomeRegistrationIntent(message: string, awaitingChoice: boolean): RegistrationIntent {
  const text = message.normalize('NFKC').replace(/[\s，。！？、,!?]/g, '')
  if (accountRecovery.test(text)) return 'other'
  if (registrationDecline.test(text)) return 'decline'
  if (staffAccount.test(text)) return 'staff'
  if (registrationTrouble.test(text)) return 'trouble'
  if (awaitingChoice && /^(?:不|不是|不用了|算了|先不了)$/.test(text)) return 'decline'
  if (awaitingChoice && /^(?:是|是的|对|对的|好|好的|嗯|可以|确认|帮我开通)$/.test(text)) return 'open'
  if (registrationQuestion.test(text)) return 'other'
  if (registrationRequest.test(text)) return 'open'
  if (/(?:没有|还没|没(?:有)?办过|找不到).{0,8}(?:账号|账户|帐号)|我是新生|第一次用/.test(text)) return 'clarify'
  return 'other'
}
