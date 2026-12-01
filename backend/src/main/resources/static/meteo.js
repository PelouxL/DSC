// ----- Widget météo (Open-Meteo, sans clé API) -----
const codesMeteo = {
    0: ['☀️', 'Ciel dégagé'], 1: ['🌤️', 'Peu nuageux'], 2: ['⛅', 'Partiellement nuageux'], 3: ['☁️', 'Couvert'],
    45: ['🌫️', 'Brouillard'], 48: ['🌫️', 'Brouillard givrant'],
    51: ['🌦️', 'Bruine légère'], 53: ['🌦️', 'Bruine'], 55: ['🌧️', 'Bruine forte'],
    61: ['🌧️', 'Pluie faible'], 63: ['🌧️', 'Pluie'], 65: ['🌧️', 'Forte pluie'],
    71: ['🌨️', 'Neige faible'], 73: ['🌨️', 'Neige'], 75: ['❄️', 'Forte neige'],
    80: ['🌦️', 'Averses'], 81: ['🌧️', 'Averses'], 82: ['⛈️', 'Fortes averses'],
    95: ['⛈️', 'Orage'], 96: ['⛈️', 'Orage et grêle'], 99: ['⛈️', 'Orage et grêle']
};

// Renvoie [emoji, description] pour un code météo
function icone(codeMeteo) {
    return codesMeteo[codeMeteo] || ['🌡️', '—'];
}


let meteoAffichee = false;

function afficherSecours(raison) {
    if (meteoAffichee) {
        return;
    }
    meteoAffichee = true;
    console.warn('Météo :', raison);
    document.getElementById('meteoActuelle').innerHTML =
        '<div class="flex h-20 w-20 shrink-0 items-center justify-center rounded-full bg-emerald-50 text-5xl">🌊</div>'
        + '<div class="text-slate-600">'
        + '<p class="font-semibold text-emerald-800">Prévisions momentanément indisponibles</p>'
        + '<a href="https://meteofrance.com/previsions-meteo-france/boulogne-sur-mer/62200" target="_blank" rel="noopener"'
        + ' class="mt-1 inline-block text-sm font-semibold text-emerald-700 hover:underline">Voir la météo sur Météo-France →</a>'
        + '</div>';
    document.getElementById('meteoJours').innerHTML = '';
    document.getElementById('majMeteo').textContent = 'hors ligne';
}

// Au bout de 6 s on arrête d'afficher « chargement »
setTimeout(function () {
    afficherSecours('délai dépassé (requête bloquée ou réseau lent)');
}, 6000);

const urlMeteo = 'https://api.open-meteo.com/v1/forecast?latitude=50.7264&longitude=1.6147'
    + '&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code'
    + '&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=Europe%2FParis&forecast_days=5';

fetch(urlMeteo)
    .then(function (reponse) {
        if (!reponse.ok) {
            throw new Error('HTTP ' + reponse.status);
        }
        return reponse.json();
    })
    .then(function (json) {
        if (meteoAffichee) {
            return;
        }
        meteoAffichee = true;

        const actuel = json.current;
        const infosMeteo = icone(actuel.weather_code);
        const emoji = infosMeteo[0];
        const description = infosMeteo[1];

        document.getElementById('meteoActuelle').innerHTML =
            '<div class="flex h-20 w-20 shrink-0 items-center justify-center rounded-full bg-emerald-50 text-5xl">' + emoji + '</div>'
            + '<div>'
            + '<p class="text-4xl font-extrabold text-emerald-700">' + Math.round(actuel.temperature_2m) + '°C</p>'
            + '<p class="text-slate-600">' + description + '</p>'
            + '<p class="mt-1 text-xs text-slate-500">Ressenti ' + Math.round(actuel.apparent_temperature) + '° · Vent '
            + Math.round(actuel.wind_speed_10m) + ' km/h · Humidité ' + actuel.relative_humidity_2m + '%</p>'
            + '</div>';

        const previsions = json.daily;
        let html = '';
        for (let i = 0; i < previsions.time.length; i++) {
            let jour;
            if (i === 0) {
                jour = 'Auj.';
            } else {
                jour = new Date(previsions.time[i] + 'T12:00').toLocaleDateString('fr-FR', { weekday: 'short' });
            }
            html += '<div class="rounded-2xl bg-emerald-50 py-3">'
                + '<p class="text-xs font-semibold uppercase text-slate-500">' + jour + '</p>'
                + '<p class="my-1 text-2xl">' + icone(previsions.weather_code[i])[0] + '</p>'
                + '<p class="text-sm"><b class="text-slate-800">' + Math.round(previsions.temperature_2m_max[i]) + '°</b> '
                + '<span class="text-slate-400">' + Math.round(previsions.temperature_2m_min[i]) + '°</span></p>'
                + '</div>';
        }
        document.getElementById('meteoJours').innerHTML = html;

        document.getElementById('majMeteo').textContent = 'mis à jour à '
            + new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
    })
    .catch(function (erreur) {
        afficherSecours(erreur);
    });

// ----- Historique météo (archives Open-Meteo) -----
const ANNEES = [2021, 2022, 2023, 2024, 2025];
const MOIS = ['Janv.', 'Févr.', 'Mars', 'Avr.', 'Mai', 'Juin', 'Juil.', 'Août', 'Sept.', 'Oct.', 'Nov.', 'Déc.'];
const VERT = '#059669'; // emerald-600 (couleur du site)
const GRIS = '#94a3b8'; // slate-400 (neutre)
const villes = {
    boulogne: { nom: 'Boulogne-sur-Mer', lat: 50.7264, lon: 1.6147, couleur: VERT },
    paris: { nom: 'Paris', lat: 48.8566, lon: 2.3522, couleur: GRIS },
    lyon: { nom: 'Lyon', lat: 45.7640, lon: 4.8357, couleur: GRIS },
    marseille: { nom: 'Marseille', lat: 43.2965, lon: 5.3698, couleur: GRIS },
    toulouse: { nom: 'Toulouse', lat: 43.6047, lon: 1.4442, couleur: GRIS },
    strasbourg: { nom: 'Strasbourg', lat: 48.5734, lon: 7.7521, couleur: GRIS }
};

// Ville de référence (en vert) : celle de l'utilisateur connecté, sinon Boulogne
let ref = 'boulogne';

const sectionHisto = document.getElementById('historique');
const villeUtilisateur = sectionHisto.dataset.ville; // undefined si non connecté
const cpUtilisateur = sectionHisto.dataset.cp;

// Cherche les coordonnées d'une ville française (le code postal sert à départager les homonymes)
function trouverVille(nom, codePostal) {
    const url = 'https://geocoding-api.open-meteo.com/v1/search?name=' + encodeURIComponent(nom)
        + '&count=10&language=fr&countryCode=FR';
    return fetch(url)
        .then(function (reponse) {
            if (!reponse.ok) {
                throw new Error('HTTP ' + reponse.status);
            }
            return reponse.json();
        })
        .then(function (json) {
            const resultats = json.results || [];
            if (resultats.length === 0) {
                return null; // ville inconnue
            }
            let choix = resultats[0];
            for (let i = 0; i < resultats.length; i++) {
                if (codePostal && resultats[i].postcodes && resultats[i].postcodes.includes(codePostal)) {
                    choix = resultats[i];
                    break;
                }
            }
            return { nom: choix.name, lat: choix.latitude, lon: choix.longitude };
        });
}

// La ville de l'utilisateur devient la référence (en vert), Boulogne passe en gris
function definirVilleReference(trouvee) {
    if (!trouvee) {
        return; // pas connecté ou ville introuvable : on garde Boulogne
    }
    let id = null;
    for (const idVille in villes) {
        if (villes[idVille].nom === trouvee.nom) {
            id = idVille; // ville déjà dans la liste (ex : Paris)
        }
    }
    if (id === null) {
        id = 'utilisateur';
        villes.utilisateur = { nom: trouvee.nom, lat: trouvee.lat, lon: trouvee.lon };
    }
    villes.boulogne.couleur = GRIS;
    villes[id].couleur = VERT;
    ref = id;
}

function urlArchive(ville) {
    return 'https://archive-api.open-meteo.com/v1/archive'
        + '?latitude=' + ville.lat + '&longitude=' + ville.lon
        + '&start_date=' + ANNEES[0] + '-01-01&end_date=' + ANNEES[ANNEES.length - 1] + '-12-31'
        + '&daily=temperature_2m_max&timezone=Europe%2FParis';
}

// Transforme les données journalières en { "2023": [12 moyennes mensuelles], ... } + jours > 30 °C
function analyser(json) {
    const somme = {};
    const nb = {};
    const chaleur = {};

    // On additionne les températures par année et par mois
    for (let i = 0; i < json.daily.time.length; i++) {
        const date = json.daily.time[i];
        const temperature = json.daily.temperature_2m_max[i];
        if (temperature === null) {
            continue; // jour sans donnée : on passe au suivant
        }
        const morceaux = date.split('-');       // '2023-07-14' → ['2023', '07', '14']
        const annee = morceaux[0];              // '2023'
        const mois = Number(morceaux[1]) - 1;   // '07'

        if (!somme[annee]) {
            somme[annee] = [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0];
            nb[annee] = [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0];
            chaleur[annee] = 0;
        }
        somme[annee][mois] += temperature;
        nb[annee][mois]++;
        if (temperature > 30) {
            chaleur[annee]++;
        }
    }

    // Moyenne de chaque mois, pour chaque année
    const parAnnee = {};
    for (const annee in somme) {
        parAnnee[annee] = [];
        for (let m = 0; m < 12; m++) {
            if (nb[annee][m] > 0) {
                parAnnee[annee].push(somme[annee][m] / nb[annee][m]);
            } else {
                parAnnee[annee].push(null);
            }
        }
    }

    // Moyenne de chaque mois sur toutes les années
    parAnnee.moyenne = [];
    for (let m = 0; m < 12; m++) {
        let total = 0;
        let compte = 0;
        for (let j = 0; j < ANNEES.length; j++) {
            const valeursAnnee = parAnnee[ANNEES[j]];
            if (valeursAnnee && valeursAnnee[m] != null) {
                total += valeursAnnee[m];
                compte++;
            }
        }
        if (compte > 0) {
            parAnnee.moyenne.push(total / compte);
        } else {
            parAnnee.moyenne.push(null);
        }
    }

    return { parAnnee: parAnnee, chaleur: chaleur };
}

let graphique;
const donnees = {};

function dessiner(choix) {
    const idVilles = [ref, selectVille.value];
    const series = [];

    for (let i = 0; i < idVilles.length; i++) {
        const idVille = idVilles[i];
        const ville = villes[idVille];
        const valeurs = donnees[idVille].parAnnee[choix];

        const data = [];
        for (let m = 0; m < valeurs.length; m++) {
            if (valeurs[m] == null) {
                data.push(null);
            } else {
                data.push(Math.round(valeurs[m] * 10) / 10);
            }
        }

        series.push({
            label: ville.nom,
            data: data,
            borderColor: ville.couleur,
            backgroundColor: ville.couleur,
            borderWidth: 3,
            tension: 0.35,
            pointRadius: 3
        });
    }

    // On remplace les courbes
    if (graphique) {
        graphique.data.datasets = series;
        graphique.update();
        return;
    }

    // On crée le graphique
    graphique = new Chart(document.getElementById('histoGraph'), {
        type: 'line',
        data: { labels: MOIS, datasets: series },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            interaction: { mode: 'index', intersect: false },
            plugins: {
                tooltip: {
                    callbacks: {
                        label: function (contexte) {
                            return contexte.dataset.label + ' : ' + contexte.parsed.y + ' °C';
                        }
                    }
                }
            },
            scales: {
                y: { title: { display: true, text: '°C' }, grid: { color: '#e2e8f0' } },
                x: { grid: { display: false } }
            }
        }
    });
}

function afficherChaleur() {
    const idVille = selectVille.value;
    let html = '';

    for (let i = 0; i < ANNEES.length; i++) {
        const annee = ANNEES[i];
        html += '<div class="rounded-2xl bg-emerald-50 p-3">'
            + '<p class="font-semibold text-slate-500">' + annee + '</p>'
            + '<p class="mt-1"><span class="font-bold" style="color:' + VERT + '">'
            + (donnees[ref].chaleur[annee] || 0) + ' j</span> à ' + villes[ref].nom + '</p>'
            + '<p><span class="font-bold text-slate-500">' + (donnees[idVille].chaleur[annee] || 0) + ' j</span> à '
            + villes[idVille].nom + '</p>'
            + '</div>';
    }

    document.getElementById('histoChaleur').innerHTML = html;
}

// ----- Menus déroulants -----
const selectAnnee = document.getElementById('histoAnnee');
for (let i = 0; i < ANNEES.length; i++) {
    const optionAnnee = document.createElement('option');
    optionAnnee.value = ANNEES[i];
    optionAnnee.textContent = ANNEES[i];
    selectAnnee.appendChild(optionAnnee);
}

const selectVille = document.getElementById('histoVille');

// Toutes les villes sauf la référence (à appeler une fois la référence connue)
function remplirVilles() {
    for (const idVille in villes) {
        if (idVille !== ref) {
            const optionVille = document.createElement('option');
            optionVille.value = idVille;
            optionVille.textContent = villes[idVille].nom;
            selectVille.appendChild(optionVille);
        }
    }
}

// ----- Chargement des archives -----
// Cache : chaque ville n'est téléchargée qu'une seule fois
const enCours = {};

function charger(idVille) {
    if (!enCours[idVille]) {
        enCours[idVille] = fetch(urlArchive(villes[idVille]))
            .then(function (reponse) {
                if (!reponse.ok) {
                    throw new Error('HTTP ' + reponse.status);
                }
                return reponse.json();
            })
            .then(function (json) {
                donnees[idVille] = analyser(json);
            })
            .catch(function (erreur) {
                delete enCours[idVille]; // en cas d'erreur, on pourra réessayer
                throw erreur;
            });
    }
    return enCours[idVille];
}

// Charge la ville de référence + la ville choisie (2 requêtes), puis dessine
function majHistorique() {
    const idVille = selectVille.value;
    const statut = document.getElementById('histoStatut');
    statut.textContent = 'chargement…';

    Promise.all([charger(ref), charger(idVille)])
        .then(function () {
            if (typeof Chart === 'undefined') {
                throw new Error('Chart.js non chargé');
            }
            dessiner(selectAnnee.value);
            afficherChaleur();
            document.getElementById('histoTitre').textContent = villes[ref].nom + ' vs ' + villes[idVille].nom;
            statut.textContent = selectAnnee.options[selectAnnee.selectedIndex].textContent;
        })
        .catch(function (erreur) {
            console.warn('Historique :', erreur);
            statut.textContent = 'données indisponibles (connexion requise)';
        });
}

selectAnnee.addEventListener('change', majHistorique);
selectVille.addEventListener('change', majHistorique);

// On cherche d'abord la ville de l'utilisateur, puis on remplit la liste et on dessine
let preparation = Promise.resolve(null);
if (villeUtilisateur) {
    preparation = trouverVille(villeUtilisateur, cpUtilisateur).catch(function () {
        return null;
    });
}
preparation.then(function (trouvee) {
    definirVilleReference(trouvee);
    remplirVilles();
    majHistorique();
});