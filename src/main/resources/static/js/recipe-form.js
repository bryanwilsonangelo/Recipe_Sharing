document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("recipeForm");
    const titleInput = document.getElementById("title");
    const photoInput = document.getElementById("photo");
    const descInput = document.getElementById("shortDescription");
    const instructionInput = document.getElementById("instruction");

    const charCount = document.getElementById("charCount");
    const photoError = document.getElementById("photoError");
    const categoryError = document.getElementById("categoryError");

    //counter karakter di deskripsi
    if(descInput && charCount){
        charCount.textContent = descInput.value.length;

        descInput.addEventListener("input", () => {
            charCount.textContent = descInput.value.length;
        })
    }

    //validasi tipe file foto (hanya jpg / png)
    if(photoInput){
        photoInput.addEventListener("change", () =>{
            photoInput.setCustomValidity("");
            if (photoError) {
                photoError.textContent = "";
            }

            const file = photoInput.files[0];
            if (file) {
                const allowedTypes = ["image/jpeg", "image/png"];
                const batasFoto = Number(form?.dataset.batasFotoDalamByte);
                let pesan = "";
                if (!allowedTypes.includes(file.type)) {
                    pesan = "Format foto tidak valid. Harap pilih file JPG/PNG.";
                } else if (file.size > batasFoto) {
                    pesan = "Ukuran foto melebihi batas upload.";
                }
                if (pesan) {
                    if (photoError) {
                        photoError.textContent = pesan;
                    } else{
                        alert(pesan);
                    }
                    photoInput.setCustomValidity(pesan);
                }
            }
        });
    }

    //validasi sebelum form submit
    if (form) {
        form.addEventListener("submit", (event) =>{
            let isValid = true;
            if (categoryError) {
                categoryError.textContent="";
            }

            //cek apakah input hanya berisi spasi kosong
            if (titleInput && titleInput.value.trim() === "") {
                alert("Judul resep tidak boleh dikosongkan atau hanya berisi spasi.");
                isValid = false;
            } else if (titleInput && titleInput.value.length > 50) {
                alert("Judul resep maksimal 50 karakter.");
                isValid = false;
            }

            if (descInput && descInput.value.trim() === "") {
                alert("Deskripsi singkat tidak boleh dikosongkan atau hanya berisi spasi.")
                isValid = false;
            } else if (descInput && descInput.value.length > 100) {
                alert("Deskripsi singkat maksimal 100 karakter.");
                isValid = false;
            }

            if (instructionInput && instructionInput.value.trim() === "") {
                alert("Instruksi resep tidak boleh kosong atau hanya berisi spasi.")
                isValid = false;
            }

            //cek minimal 1 kategori tercentang
            const checkedCategories = document.querySelectorAll('input[name="categoryIds"]:checked');
            if (checkedCategories.length === 0) {
                if (categoryError) {
                    categoryError.textContent = "Pilih minimal satu kategori.";
                } else{
                    alert("Pilih minimal satu kategori untuk resep ini.");
                }
                isValid = false;
            }

            //jika ada yang gagal, form tidak bisa dikirim
            if (!isValid) {
                event.preventDefault();
            }
        });
    }
    
})
