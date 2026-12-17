export const colors = ['#f0623a', '#6b5bd2', '#2f7a58', '#e8a33d', '#c2417a', '#3c7dbf'];
const legacyColors: Record<string, string> = {
    '#6262d9': colors[0], '#208579': colors[4], '#c27b35': colors[2], '#cc617c': colors[3], '#438bc1': colors[1], '#8870ad': colors[5],
    '#81583d': colors[0], '#a3734e': colors[1], '#b38b59': colors[2], '#91634f': colors[3], '#73754f': colors[4], '#776153': colors[5],
};
export const subjectColor = (color: string) => legacyColors[color.toLowerCase()] || color;
