
const BASE_URL = 'http://localhost:8080/api'

export async function getCsrfHeaders(options = {}) {
  const method = (options.method || 'GET').toUpperCase()

  if (['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
    return {}
  }

  const response = await fetch(`${BASE_URL}/auth/csrf`, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
  })

  if (!response.ok) {
    throw new Error('Não foi possível obter o token de segurança.')
  }

  const csrf = await response.json()

  return {
    [csrf.headerName]: csrf.token,
  }
}
