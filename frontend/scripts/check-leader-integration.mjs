import assert from 'node:assert/strict'
import fs from 'node:fs'
import ts from 'typescript'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.dirname(path.dirname(fileURLToPath(import.meta.url)))
function loadCommonJs(relative, { transform = source => source, require = name => { throw Error('Unexpected dependency '+name) } } = {}) {
  const source = transform(fs.readFileSync(path.join(root,relative),'utf8'))
  const js = ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText
  const exports = {}
  new Function('exports','require',js)(exports,require)
  return exports
}
for (const [flag,expected] of [['',[]],['portal',['M03','M04','M05','M06','M07','M08','A02','A08','A09','A10']],['ai',['M37','A35']],[' portal, ai ',['M03','M04','M05','M06','M07','M08','A02','A08','A09','A10','M37','A35']]]) {
  const mode = loadCommonJs('src/services/integrationMode.ts', {transform: source => source.replace('import.meta.env.VITE_CAMPUS_REAL_MODULES',JSON.stringify(flag))})
  const allPages = ['M01','M03','M04','M05','M06','M07','M08','M23','M37','A01','A02','A08','A09','A10','A35','A36']
  assert.deepEqual(allPages.filter(page=>mode.usesLeaderRealApi(page)).sort(),expected.sort())
}
let tokenPresent = false
const calls = []
class ApiError extends Error { constructor(status,code,message){super(message);this.status=status;this.code=code} }
const transport = {
  ApiError, hasAccessToken: ()=>tokenPresent,
  request: async (path,options)=>{calls.push({path,options});return {from:'server'}},
  clearAccessToken: ()=>{tokenPresent=false},setAccessToken:()=>{tokenPresent=true},
}
const c = loadCommonJs('src/services/apiContracts.ts',{require: name=>{assert.equal(name,'./api');return transport}})
await assert.rejects(c.portalApi.home(), error=>error.code==='CLIENT_AUTH_REQUIRED')
await assert.rejects(c.assistantApi.query({sessionId:'s',question:'测试'}), error=>error.code==='CLIENT_AUTH_REQUIRED')
assert.equal(calls.length,0,'Missing credentials must not reach the transport')
tokenPresent=true
assert.deepEqual(await c.portalApi.notices({page:1,size:20},'公告'),{from:'server'})
assert.equal(calls.at(-1).path,'/api/mobile/notices')
assert.deepEqual(calls.at(-1).options.query,{page:1,size:20,q:'公告'})
await c.portalApi.guide('guide/id')
assert.equal(calls.at(-1).path,'/api/mobile/guides/guide%2Fid')
await c.assistantApi.feedback('faq','HELPFUL')
assert.equal(calls.at(-1).options.method,'POST')
assert.deepEqual(calls.at(-1).options.body,{qaId:'faq',rating:'HELPFUL',comment:undefined})
tokenPresent=false
await assert.rejects(c.portalApi.markRead('notice'),error=>error.code==='CLIENT_AUTH_REQUIRED')
await assert.rejects(c.assistantApi.evalRuns({page:1,size:20}),error=>error.code==='CLIENT_AUTH_REQUIRED')
assert.equal(calls.length,3)
console.log('PASS: explicit per-module flags; authenticated owner API guard; canonical paths; no anonymous real requests.')
