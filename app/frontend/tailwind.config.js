/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: '#62845E',
        'primary-hover': '#52724E',
        'primary-light': '#E8EFE7',
        secondary: '#FAF7F2',
        'secondary-dark': '#F0EBE3',
        accent: '#C8A951',
        'accent-hover': '#B89841',
        success: '#2E7D32',
        warning: '#F57C00',
        error: '#C62828',
        info: '#1565C0',
      },
      fontFamily: {
        sans: ['Plus Jakarta Sans', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
}