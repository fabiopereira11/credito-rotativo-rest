import http from 'k6/http';
import { check } from 'k6';
import { Counter, Trend } from 'k6/metrics';
import exec from 'k6/execution';

const token = open(__ENV.TOKEN_FILE).trim();
const payloads = [open('../exemplos/Aprovado.json'), open('../exemplos/Reprovado.json')];
const total = new Trend('tempo_total', true);
const violacoes = new Counter('acima_de_1s');
export const options = {
  scenarios: { credito: {executor:'constant-arrival-rate', rate: Number(__ENV.RATE || 10000),
    timeUnit:'1m', duration:__ENV.DURATION || '60s', preAllocatedVUs:30, maxVUs:100} },
  summaryTrendStats: ['avg','med','p(95)','p(99)','max'],
  thresholds: {checks:['rate==1'], dropped_iterations:['count==0'], acima_de_1s:['count==0'], http_req_failed:['rate==0']}
};
export default function() {
  const i = exec.scenario.iterationInTest % 2;
  const inicio = Date.now();
  const r = http.post((__ENV.BASE_URL || 'http://127.0.0.1:8080')+'/api/v1/credit-evaluations',payloads[i],
    {headers:{'Content-Type':'application/json', Authorization:'Bearer '+token},timeout:'3s'});
  const ms = Date.now() - inicio;
  total.add(ms);
  violacoes.add(ms > 1000 ? 1 : 0);
  check(r, {'decisao e valor corretos': x => x.status === 200 &&
      x.json('status') === (i ? 'REJECTED':'APPROVED') && x.json('approvedAmount') === (i ? 0:900)});
}
