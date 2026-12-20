
const ARCHIVES_API = "/api/archives";
const FILES_API = "/api/files";

let archives = [];
let files = [];

let currentPage = "archives";
let currentArchive = null;
let editorMode = "";
let editedId = null;
let notificationTimer = null;

const content = document.getElementById("content");
const searchInput = document.getElementById("searchInput");
const createButton = document.getElementById("createButton");
const backButton = document.getElementById("backButton");

const dialog = document.getElementById("editorDialog");
const editorForm = document.getElementById("editorForm");
const nameInput = document.getElementById("nameInput");
const sizeInput = document.getElementById("sizeInput");
const sizeField = document.getElementById("sizeField");


// ================================
// Работа с REST API
// ================================

async function request(url, method = "GET", data = null) {

    const options = {
        method: method
    };

    if (data !== null) {
        options.headers = {
            "Content-Type": "application/json"
        };

        options.body = JSON.stringify(data);
    }

    const response = await fetch(url, options);

    if (!response.ok) {

        let message = "Ошибка сервера: " + response.status;

        try {
            const error = await response.json();

            if (error.message) {
                message = error.message;
            }
        } catch (error) {
            console.error(error);
        }

        throw new Error(message);
    }

    if (response.status === 204) {
        return null;
    }

    return await response.json();
}


// ================================
// Загрузка данных
// ================================

async function loadData() {

    try {

        archives = await request(ARCHIVES_API);
        files = await request(FILES_API);

        if (currentArchive !== null) {

            const updatedArchive =
                findArchive(currentArchive.id);

            if (updatedArchive === null) {
                currentPage = "archives";
            }

            currentArchive = updatedArchive;
        }

        updateStatistics();
        updateServerStatus(true);
        updatePage();
        renderContent();

    } catch (error) {

        updateServerStatus(false);
        showNotification(error.message, true);

        content.replaceChildren(
            createElement(
                "div",
                "empty-state",
                "Не удалось загрузить данные"
            )
        );
    }
}


// ================================
// Статистика
// ================================

function updateStatistics() {

    let totalSize = 0;

    for (const file of files) {
        totalSize += Number(file.sizeBytes);
    }

    document.getElementById("archiveCount")
        .textContent = archives.length;

    document.getElementById("fileCount")
        .textContent = files.length;

    document.getElementById("totalSize")
        .textContent = formatSize(totalSize);
}


function formatSize(bytes) {

    if (bytes < 1024) {
        return bytes + " Б";
    }

    if (bytes < 1024 * 1024) {
        return (bytes / 1024).toFixed(1) + " КБ";
    }

    if (bytes < 1024 * 1024 * 1024) {
        return (bytes / (1024 * 1024))
            .toFixed(1) + " МБ";
    }

    return (bytes / (1024 * 1024 * 1024))
        .toFixed(1) + " ГБ";
}


function formatDate(value) {

    if (!value) {
        return "—";
    }

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return "—";
    }

    return date.toLocaleString("ru-RU");
}


// ================================
// Навигация
// ================================

function showArchives() {

    currentPage = "archives";
    currentArchive = null;
    searchInput.value = "";

    updatePage();
    renderContent();
}


function showFiles() {

    currentPage = "files";
    currentArchive = null;
    searchInput.value = "";

    updatePage();
    renderContent();
}


function openArchive(id) {

    currentArchive = findArchive(id);

    if (currentArchive === null) {
        showNotification("Архив не найден", true);
        return;
    }

    currentPage = "archive";
    searchInput.value = "";

    updatePage();
    renderContent();
}


function updatePage() {

    const title = document.getElementById("pageTitle");
    const description =
        document.getElementById("pageDescription");

    const archivesNav =
        document.getElementById("archivesNav");

    const filesNav =
        document.getElementById("filesNav");

    archivesNav.classList.toggle(
        "active",
        currentPage !== "files"
    );

    filesNav.classList.toggle(
        "active",
        currentPage === "files"
    );

    backButton.hidden = currentPage !== "archive";

    if (currentPage === "archives") {

        title.textContent = "Все архивы";

        description.textContent =
            "Управление архивами и файлами";

        createButton.textContent = "+ Создать архив";

    } else if (currentPage === "files") {

        title.textContent = "Все файлы";

        description.textContent =
            "Просмотр и управление файлами";

        createButton.textContent = "+ Создать файл";

    } else {

        title.textContent = currentArchive.title;

        description.textContent =
            "Содержимое архива";

        createButton.textContent = "+ Добавить файл";
    }
}


// ================================
// Поиск объектов
// ================================

function findArchive(id) {

    for (const archive of archives) {

        if (archive.id === id) {
            return archive;
        }
    }

    return null;
}


function findFile(id) {

    for (const file of files) {

        if (file.id === id) {
            return file;
        }
    }

    return null;
}


// ================================
// Вспомогательные функции DOM
// ================================

function createElement(tag, className, text) {

    const element = document.createElement(tag);

    if (className) {
        element.className = className;
    }

    if (text !== undefined) {
        element.textContent = text;
    }

    return element;
}


function createAction(text, style, action) {

    const button = createElement(
        "button",
        "button " + style,
        text
    );

    button.type = "button";
    button.addEventListener("click", action);

    return button;
}


// ================================
// Отображение содержимого
// ================================

function renderContent() {

    content.replaceChildren();

    if (currentPage === "archives") {
        renderArchives();
    } else if (currentPage === "files") {
        renderFiles(files);
    } else if (currentArchive !== null) {
        renderFiles(currentArchive.files || []);
    }
}


function renderArchives() {

    const query = searchInput.value
        .trim()
        .toLowerCase();

    const grid = createElement("div", "archive-grid");

    for (const archive of archives) {

        if (!archive.title.toLowerCase().includes(query)) {
            continue;
        }

        grid.appendChild(createArchiveCard(archive));
    }

    if (grid.children.length === 0) {

        content.appendChild(
            createElement(
                "div",
                "empty-state",
                "Архивы не найдены"
            )
        );

    } else {
        content.appendChild(grid);
    }
}


function createArchiveCard(archive) {

    const card = createElement("article", "archive-card");

    const icon = createElement(
        "div",
        "folder-icon",
        "▣"
    );

    const title = createElement("h3", "", archive.title);

    const archiveFiles = archive.files || [];

    let size = 0;

    for (const file of archiveFiles) {
        size += Number(file.sizeBytes);
    }

    const count = createElement(
        "p",
        "",
        "Файлов: " + archiveFiles.length
    );

    const total = createElement(
        "p",
        "",
        "Размер: " + formatSize(size)
    );

    const date = createElement(
        "p",
        "",
        formatDate(archive.createdAt)
    );

    const actions = createElement("div", "card-actions");

    actions.appendChild(
        createAction("Открыть", "primary", function () {
            openArchive(archive.id);
        })
    );

    actions.appendChild(
        createAction("Изменить", "secondary", function () {
            editArchive(archive.id);
        })
    );

    actions.appendChild(
        createAction("Удалить", "danger", function () {
            deleteArchive(archive.id);
        })
    );

    card.append(icon, title, count, total, date, actions);

    return card;
}


// ================================
// Отображение файлов
// ================================

function renderFiles(source) {

    const query = searchInput.value
        .trim()
        .toLowerCase();

    const wrapper = createElement("div", "table-wrapper");
    const table = createElement("table", "file-table");

    const head = document.createElement("thead");
    const headRow = document.createElement("tr");

    const headers = [
        "Название файла",
        "Размер",
        "Действия"
    ];

    for (const header of headers) {

        headRow.appendChild(
            createElement("th", "", header)
        );
    }

    head.appendChild(headRow);

    const body = document.createElement("tbody");

    for (const file of source) {

        if (!file.name.toLowerCase().includes(query)) {
            continue;
        }

        const row = document.createElement("tr");

        row.appendChild(
            createElement("td", "", file.name)
        );

        row.appendChild(
            createElement(
                "td",
                "",
                formatSize(file.sizeBytes)
            )
        );

        const actionsCell = document.createElement("td");

        const actions =
            createElement("div", "file-actions");

        actions.appendChild(
            createAction(
                "Изменить",
                "secondary",
                function () {
                    editFile(file.id);
                }
            )
        );

        if (currentPage === "archive") {

            actions.appendChild(
                createAction(
                    "Извлечь",
                    "secondary",
                    function () {
                        removeFileFromArchive(file.name);
                    }
                )
            );
        }

        actions.appendChild(
            createAction(
                "Удалить",
                "danger",
                function () {
                    deleteFile(file.id);
                }
            )
        );

        actionsCell.appendChild(actions);
        row.appendChild(actionsCell);
        body.appendChild(row);
    }

    if (body.children.length === 0) {

        content.appendChild(
            createElement(
                "div",
                "empty-state",
                "Файлы не найдены"
            )
        );

        return;
    }

    table.append(head, body);
    wrapper.appendChild(table);
    content.appendChild(wrapper);
}


// ================================
// Диалог создания и редактирования
// ================================

function openEditor(mode, title, name, size, id) {

    editorMode = mode;
    editedId = id;

    document.getElementById("dialogTitle")
        .textContent = title;

    const isArchive =
        mode === "createArchive" ||
        mode === "editArchive";

    document.getElementById("nameLabel")
        .textContent = isArchive
            ? "Название архива"
            : "Название файла";

    sizeField.hidden = isArchive;
    sizeInput.required = !isArchive;
    sizeInput.disabled = isArchive;

    nameInput.value = name || "";
    sizeInput.value = size || 0;

    dialog.showModal();
    nameInput.focus();
}


function createObject() {

    if (currentPage === "archives") {

        openEditor(
            "createArchive",
            "Создание архива",
            "",
            0,
            null
        );

    } else if (currentPage === "files") {

        openEditor(
            "createFile",
            "Создание файла",
            "",
            0,
            null
        );

    } else {

        openEditor(
            "addFile",
            "Добавление файла в архив",
            "",
            0,
            currentArchive.id
        );
    }
}


function editArchive(id) {

    const archive = findArchive(id);

    if (archive === null) {
        return;
    }

    openEditor(
        "editArchive",
        "Редактирование архива",
        archive.title,
        0,
        id
    );
}


function editFile(id) {

    const file = findFile(id);

    if (file === null) {
        return;
    }

    openEditor(
        "editFile",
        "Редактирование файла",
        file.name,
        file.sizeBytes,
        id
    );
}


// ================================
// Сохранение данных
// ================================

async function saveObject(event) {

    event.preventDefault();

    const name = nameInput.value.trim();
    const size = Number(sizeInput.value);

    if (name.length === 0) {

        showNotification(
            "Название не может быть пустым",
            true
        );

        return;
    }

    if (!sizeInput.disabled &&
        (!Number.isSafeInteger(size) || size < 0)) {

        showNotification(
            "Укажите корректный размер файла",
            true
        );

        return;
    }

    const submitButton =
        editorForm.querySelector('button[type="submit"]');

    submitButton.disabled = true;

    try {

        switch (editorMode) {

            case "createArchive":

                await request(
                    ARCHIVES_API,
                    "POST",
                    { title: name }
                );

                break;

            case "editArchive":

                await request(
                    ARCHIVES_API + "/" + editedId,
                    "PUT",
                    { title: name }
                );

                break;

            case "createFile":

                await request(
                    FILES_API,
                    "POST",
                    {
                        name: name,
                        sizeBytes: size
                    }
                );

                break;

            case "editFile":

                await request(
                    FILES_API + "/" + editedId,
                    "PUT",
                    {
                        name: name,
                        sizeBytes: size
                    }
                );

                break;

            case "addFile":

                await request(
                    ARCHIVES_API + "/" + editedId + "/files",
                    "POST",
                    {
                        name: name,
                        sizeBytes: size
                    }
                );

                break;
        }

        dialog.close();

        showNotification("Изменения сохранены");

        await loadData();

    } catch (error) {

        showNotification(error.message, true);

    } finally {

        submitButton.disabled = false;
    }
}


// ================================
// Удаление архивов и файлов
// ================================

async function deleteArchive(id) {

    const archive = findArchive(id);

    if (archive === null) {
        return;
    }

    const confirmed = confirm(
        'Удалить архив "' + archive.title +
        '" вместе с его файлами?'
    );

    if (!confirmed) {
        return;
    }

    try {

        await request(
            ARCHIVES_API + "/" + id,
            "DELETE"
        );

        showNotification("Архив удалён");

        await loadData();

    } catch (error) {

        showNotification(error.message, true);
    }
}


async function deleteFile(id) {

    const file = findFile(id);

    if (file === null) {
        return;
    }

    const confirmed = confirm(
        'Удалить файл "' + file.name + '"?'
    );

    if (!confirmed) {
        return;
    }

    try {

        await request(
            FILES_API + "/" + id,
            "DELETE"
        );

        showNotification("Файл удалён");

        await loadData();

    } catch (error) {

        showNotification(error.message, true);
    }
}


async function removeFileFromArchive(fileName) {

    const confirmed = confirm(
        'Извлечь файл "' + fileName +
        '" из архива?'
    );

    if (!confirmed) {
        return;
    }

    try {

        await request(
            ARCHIVES_API + "/" +
            currentArchive.id + "/files",
            "DELETE",
            { fileName: fileName }
        );

        showNotification("Файл извлечён из архива");

        await loadData();

    } catch (error) {

        showNotification(error.message, true);
    }
}


// ================================
// Уведомления и состояние сервера
// ================================

function showNotification(message, isError = false) {

    const notification =
        document.getElementById("notification");

    clearTimeout(notificationTimer);

    notification.textContent = message;
    notification.hidden = false;

    notification.classList.toggle("error", isError);

    notificationTimer = setTimeout(function () {
        notification.hidden = true;
    }, 3500);
}


function updateServerStatus(online) {

    const dot = document.getElementById("statusDot");
    const status = document.getElementById("serverStatus");

    dot.classList.toggle("online", online);
    dot.classList.toggle("offline", !online);

    status.textContent = online
        ? "Сервер подключён"
        : "Нет подключения";
}


// ================================
// Обработчики событий
// ================================

document.getElementById("archivesNav")
    .addEventListener("click", showArchives);

document.getElementById("filesNav")
    .addEventListener("click", showFiles);

backButton.addEventListener("click", showArchives);

createButton.addEventListener("click", createObject);

searchInput.addEventListener("input", renderContent);

editorForm.addEventListener("submit", saveObject);

document.getElementById("closeDialog")
    .addEventListener("click", function () {
        dialog.close();
    });

document.getElementById("cancelButton")
    .addEventListener("click", function () {
        dialog.close();
    });


// ================================
// Запуск приложения
// ================================

loadData();
