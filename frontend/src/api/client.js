import axios from 'axios'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  timeout: 8000,
})

api.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const data = error.response?.data
    return Promise.reject({
      message:
        data?.message || 'Connexion au serveur impossible. Vérifiez que le serveur est démarré.',
      champs: data?.champs || {},
    })
  },
)
